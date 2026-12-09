package es.ilerna.psp.gmm.worker;

import es.ilerna.psp.gmm.procesos.ConfiguracionProceso;
import es.ilerna.psp.gmm.procesos.EjecutorProcesos;
import es.ilerna.psp.gmm.procesos.EstadoProceso;
import es.ilerna.psp.gmm.procesos.ResultadoProceso;
import es.ilerna.psp.gmm.util.GestorLogs;
import es.ilerna.psp.gmm.util.ValidadorRutas;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Orquestador del Modulo 05 (M5.1, M5.3 y M5.4).
 * <p>
 * Inicia cinco subprocesos independientes de {@link ProcesadorFichero} (uno por
 * cada vocal A, E, I, O, U) tanto en modo secuencial como en modo concurrente,
 * compara los tiempos medidos mediante {@code System.nanoTime()} y verifica los
 * recuentos frente a una comprobacion secuencial de referencia.
 */
public class Lanzador {

    private static final List<Character> VOCALES = List.of('A', 'E', 'I', 'O', 'U');

    private final EjecutorProcesos ejecutor;
    private final GestorLogs gestorLogs;

    public Lanzador(EjecutorProcesos ejecutor, GestorLogs gestorLogs) {
        this.ejecutor = ejecutor;
        this.gestorLogs = gestorLogs;
    }

    /**
     * Ejecuta el analisis completo (secuencial + concurrente + verificacion)
     * sobre el fichero de entrada guardando resultados y ficheros de error en
     * {@code directorioResultados}.
     *
     * @param rutaEntradaTexto ruta del fichero a analizar
     * @param directorioResultados carpeta donde almacenar {@code Resultado_X.txt} y {@code Errores_X.txt}
     * @return informe completo de la comparacion
     * @throws IOException si falla la preparacion o lectura de resultados
     */
    public InformeParalelo ejecutarAnalisis(String rutaEntradaTexto, Path directorioResultados) throws IOException {
        Path ficheroEntrada = ValidadorRutas.validarFicheroLegible(rutaEntradaTexto);
        Path dirSalida = ValidadorRutas.asegurarDirectorio(directorioResultados);

        // 1. Ejecucion secuencial (iniciar y esperar cada proceso antes del siguiente)
        long inicioSecuencial = System.nanoTime();
        List<ResultadoVocal> resultadosSecuenciales = ejecutarSecuencial(ficheroEntrada, dirSalida);
        long duracionSecuencialNs = System.nanoTime() - inicioSecuencial;

        // 2. Ejecucion concurrente (lanzar los 5 procesos antes de esperar su finalizacion)
        long inicioConcurrente = System.nanoTime();
        List<ResultadoVocal> resultadosConcurrentes = ejecutarConcurrente(ficheroEntrada, dirSalida);
        long duracionConcurrenteNs = System.nanoTime() - inicioConcurrente;

        // 3. Comprobacion secuencial de referencia en el proceso actual
        Map<Character, Long> referencia = calcularReferencia(ficheroEntrada);

        boolean todoCompletado = true;
        boolean coincideReferencia = true;
        for (ResultadoVocal rv : resultadosConcurrentes) {
            if (rv.codigoSalida() == null || rv.codigoSalida() != 0 || rv.recuento() == null) {
                todoCompletado = false;
                coincideReferencia = false;
            } else {
                Long esperado = referencia.get(rv.vocal());
                if (!rv.recuento().equals(esperado)) {
                    coincideReferencia = false;
                }
            }
        }
        for (ResultadoVocal rv : resultadosSecuenciales) {
            if (rv.codigoSalida() == null || rv.codigoSalida() != 0) {
                todoCompletado = false;
            }
        }

        if (gestorLogs != null) {
            gestorLogs.registrar("MODULO_05", String.format(
                    "Fichero=%s | Secuencial=%.2f ms | Concurrente=%.2f ms | CoincideRef=%s",
                    ficheroEntrada.getFileName(),
                    duracionSecuencialNs / 1_000_000.0,
                    duracionConcurrenteNs / 1_000_000.0,
                    coincideReferencia
            ));
        }

        return new InformeParalelo(
                ficheroEntrada,
                dirSalida,
                resultadosConcurrentes,
                referencia,
                duracionSecuencialNs,
                duracionConcurrenteNs,
                todoCompletado && coincideReferencia,
                coincideReferencia
        );
    }

    private List<ResultadoVocal> ejecutarSecuencial(Path ficheroEntrada, Path dirSalida) throws IOException {
        List<ResultadoVocal> lista = new ArrayList<>();
        for (char vocal : VOCALES) {
            Path salida = dirSalida.resolve("Resultado_" + vocal + ".txt");
            Path error = dirSalida.resolve("Errores_" + vocal + ".txt");
            List<String> cmd = construirComandoWorker(ficheroEntrada, vocal, salida);

            ConfiguracionProceso config = ConfiguracionProceso.builder(cmd)
                    .ficheroError(error)
                    .timeoutSegundos(30L)
                    .build();

            ResultadoProceso res = ejecutor.ejecutar(config);
            Long recuento = (res.codigoSalida() != null && res.codigoSalida() == 0)
                    ? leerTotalDesdeFichero(salida)
                    : null;
            lista.add(new ResultadoVocal(vocal, res.pid(), salida, error, res.codigoSalida(), res.estado(), recuento));
        }
        return lista;
    }

    private List<ResultadoVocal> ejecutarConcurrente(Path ficheroEntrada, Path dirSalida) throws IOException {
        List<ProcesoPendiente> pendientes = new ArrayList<>();

        // Fase 1: lanzar los cinco procesos antes de esperar a ninguno
        for (char vocal : VOCALES) {
            Path salida = dirSalida.resolve("Resultado_" + vocal + ".txt");
            Path error = dirSalida.resolve("Errores_" + vocal + ".txt");
            List<String> cmd = construirComandoWorker(ficheroEntrada, vocal, salida);

            ConfiguracionProceso config = ConfiguracionProceso.builder(cmd)
                    .ficheroError(error)
                    .build();

            Instant inicio = Instant.now();
            long inicioNs = System.nanoTime();
            Process proceso = ejecutor.iniciarProceso(config);
            pendientes.add(new ProcesoPendiente(vocal, proceso, String.join(" ", cmd), salida, error, inicio, inicioNs));
        }

        // Fase 2: esperar a la finalizacion de todos los procesos
        List<ResultadoVocal> resultados = new ArrayList<>();
        for (ProcesoPendiente p : pendientes) {
            Integer codigoSalida = null;
            EstadoProceso estado;
            boolean forzosa = false;

            try {
                boolean terminado = p.proceso().waitFor(30, TimeUnit.SECONDS);
                if (!terminado) {
                    forzosa = ejecutor.aplicarProtocoloCancelacion(p.proceso(), false);
                    estado = EstadoProceso.TIMEOUT;
                } else {
                    codigoSalida = !p.proceso().isAlive() ? p.proceso().exitValue() : null;
                    estado = (codigoSalida != null && codigoSalida == 0)
                            ? EstadoProceso.COMPLETADO
                            : EstadoProceso.ERROR;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                forzosa = ejecutor.aplicarProtocoloCancelacion(p.proceso(), false);
                estado = EstadoProceso.CANCELADO;
            }

            if (codigoSalida == null && !p.proceso().isAlive()) {
                codigoSalida = p.proceso().exitValue();
            }

            Instant fin = Instant.now();
            long duracionMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - p.inicioNs());
            ejecutor.registrarResultado(new ResultadoProceso(
                    p.proceso().pid(),
                    p.comandoTexto(),
                    Path.of("").toAbsolutePath().normalize().toString(),
                    p.inicio(),
                    fin,
                    duracionMs,
                    codigoSalida,
                    estado,
                    "",
                    "",
                    null,
                    forzosa
            ));

            Long recuento = (codigoSalida != null && codigoSalida == 0)
                    ? leerTotalDesdeFichero(p.ficheroSalida())
                    : null;
            resultados.add(new ResultadoVocal(
                    p.vocal(),
                    p.proceso().pid(),
                    p.ficheroSalida(),
                    p.ficheroError(),
                    codigoSalida,
                    estado,
                    recuento
            ));
        }
        return resultados;
    }

    private List<String> construirComandoWorker(Path ficheroEntrada, char vocal, Path ficheroSalida) {
        return EjecutorProcesos.construirComandoJava(
                ProcesadorFichero.class.getName(),
                List.of(
                        ficheroEntrada.toAbsolutePath().normalize().toString(),
                        String.valueOf(vocal),
                        ficheroSalida.toAbsolutePath().normalize().toString()
                )
        );
    }

    private Long leerTotalDesdeFichero(Path ficheroResultado) {
        if (!Files.exists(ficheroResultado)) {
            return null;
        }
        try {
            List<String> lineas = Files.readAllLines(ficheroResultado, StandardCharsets.UTF_8);
            for (String linea : lineas) {
                if (linea.startsWith("Total=")) {
                    return Long.parseLong(linea.substring("Total=".length()).trim());
                }
            }
        } catch (IOException | NumberFormatException ignored) {
            return null;
        }
        return null;
    }

    private Map<Character, Long> calcularReferencia(Path ficheroEntrada) throws IOException {
        Map<Character, Long> mapa = new LinkedHashMap<>();
        for (char v : VOCALES) {
            mapa.put(v, ProcesadorFichero.contarVocalEnFichero(ficheroEntrada, v, Character.toLowerCase(v)));
        }
        return mapa;
    }

    private record ProcesoPendiente(
            char vocal,
            Process proceso,
            String comandoTexto,
            Path ficheroSalida,
            Path ficheroError,
            Instant inicio,
            long inicioNs
    ) {
    }

    /**
     * Resultado individual del procesamiento de una vocal.
     */
    public record ResultadoVocal(
            char vocal,
            Long pid,
            Path ficheroSalida,
            Path ficheroError,
            Integer codigoSalida,
            EstadoProceso estado,
            Long recuento
    ) {
    }

    /**
     * Informe global de la comparacion secuencial vs concurrente.
     */
    public record InformeParalelo(
            Path ficheroEntrada,
            Path directorioResultados,
            List<ResultadoVocal> resultadosVocales,
            Map<Character, Long> recuentoReferencia,
            long tiempoSecuencialNs,
            long tiempoConcurrenteNs,
            boolean operacionCompletada,
            boolean coincideReferencia
    ) {
        public double getTiempoSecuencialMs() {
            return tiempoSecuencialNs / 1_000_000.0;
        }

        public double getTiempoConcurrenteMs() {
            return tiempoConcurrenteNs / 1_000_000.0;
        }
    }
}
