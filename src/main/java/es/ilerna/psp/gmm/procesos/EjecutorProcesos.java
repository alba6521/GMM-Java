package es.ilerna.psp.gmm.procesos;

import es.ilerna.psp.gmm.util.GestorLogs;
import es.ilerna.psp.gmm.util.SistemaOperativo;
import es.ilerna.psp.gmm.util.ValidadorRutas;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/*Componente reutilizable para la construccion, lanzamiento, sincronizacion, cancelacion y registro de procesos del sistema mediante {@link ProcessBuilder}.*/
public class EjecutorProcesos {

    private final GestorLogs gestorLogs;
    private final List<ResultadoProceso> historial = Collections.synchronizedList(new ArrayList<>());

    /*Crea un ejecutor conectado al gestor de logs indicado.*/
    public EjecutorProcesos(GestorLogs gestorLogs) {
        this.gestorLogs = gestorLogs;
    }

    /*Ejecuta un proceso segun la configuracion especificada y registra el resultado en el historial y en el fichero de log.*/
    public ResultadoProceso ejecutar(ConfiguracionProceso config) {
        String comandoTexto = String.join(" ", config.getComando());
        String dirTexto = config.getDirectorioTrabajo() != null
                ? config.getDirectorioTrabajo().toAbsolutePath().normalize().toString()
                : Path.of("").toAbsolutePath().normalize().toString();

        Instant inicio = Instant.now();
        long inicioNano = System.nanoTime();

        ProcessBuilder pb = crearProcessBuilder(config);
        Process proceso;
        try {
            proceso = pb.start();
        } catch (IOException e) {
            Instant fin = Instant.now();
            long duracionMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioNano);
            ResultadoProceso resultado = new ResultadoProceso(
                    null,
                    comandoTexto,
                    dirTexto,
                    inicio,
                    fin,
                    duracionMs,
                    null,
                    EstadoProceso.NO_INICIADO,
                    "",
                    "",
                    "No se pudo iniciar el proceso: " + e.getMessage(),
                    false
            );
            registrarResultado(resultado);
            return resultado;
        }

        Long pid = obtenerPidSeguro(proceso);
        if (config.isMostrarTrazasCicloVida()) {
            System.out.println("  -> Proceso iniciado (PID=" + (pid != null ? pid : "N/A") + "): " + comandoTexto);
        }

        CapturaFlujos captura = iniciarCapturaFlujos(proceso, config);

        boolean terminadoPorTimeout = false;
        boolean cancelacionForzosa = false;
        String mensajeError = null;

        try {
            if (config.getTimeoutSegundos() != null && config.getTimeoutSegundos() > 0) {
                boolean finalizadoATiempo = proceso.waitFor(config.getTimeoutSegundos(), TimeUnit.SECONDS);
                if (!finalizadoATiempo) {
                    terminadoPorTimeout = true;
                    cancelacionForzosa = aplicarProtocoloCancelacion(proceso, config.isMostrarTrazasCicloVida());
                }
            } else {
                proceso.waitFor();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            cancelacionForzosa = aplicarProtocoloCancelacion(proceso, config.isMostrarTrazasCicloVida());
            mensajeError = "Espera interrumpida: " + e.getMessage();
            Instant fin = Instant.now();
            long duracionMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioNano);
            captura.esperarLectores(1000);
            ResultadoProceso resultado = new ResultadoProceso(
                    pid,
                    comandoTexto,
                    dirTexto,
                    inicio,
                    fin,
                    duracionMs,
                    proceso.isAlive() ? null : proceso.exitValue(),
                    EstadoProceso.CANCELADO,
                    captura.getStdout(),
                    captura.getStderr(),
                    mensajeError,
                    cancelacionForzosa
            );
            registrarResultado(resultado);
            return resultado;
        }

        captura.esperarLectores(2000);

        Instant fin = Instant.now();
        long duracionMs = Math.max(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioNano),
                Duration.between(inicio, fin).toMillis());

        Integer codigoSalida = null;
        if (!proceso.isAlive()) {
            codigoSalida = proceso.exitValue();
        }

        EstadoProceso estado;
        if (terminadoPorTimeout) {
            estado = EstadoProceso.TIMEOUT;
            mensajeError = "El proceso supero el tiempo limite de " + config.getTimeoutSegundos() + " s y fue terminado.";
        } else if (codigoSalida != null && codigoSalida == 0) {
            estado = EstadoProceso.COMPLETADO;
        } else {
            estado = EstadoProceso.ERROR;
            mensajeError = "El proceso finalizo con codigo de salida distinto de cero (" + codigoSalida + ").";
        }

        ResultadoProceso resultado = new ResultadoProceso(
                pid,
                comandoTexto,
                dirTexto,
                inicio,
                fin,
                duracionMs,
                codigoSalida,
                estado,
                captura.getStdout(),
                captura.getStderr(),
                mensajeError,
                cancelacionForzosa
        );
        registrarResultado(resultado);
        return resultado;
    }

    /*Inicia un proceso en segundo plano usando {@link ProcessBuilder} con la configuracion indicada, para escenarios que requieren control manual o lanzamiento paralelo.*/
    public Process iniciarProceso(ConfiguracionProceso config) throws IOException {
        ProcessBuilder pb = crearProcessBuilder(config);
        return pb.start();
    }

    /*Registra un resultado construido externamente (por ejemplo, tras espera paralela o cancelacion manual) en el historial y log.*/
    public void registrarResultado(ResultadoProceso resultado) {
        historial.add(resultado);
        if (gestorLogs != null) {
            gestorLogs.registrar("PROCESO", String.format(
                    "Estado=%s | PID=%s | Salida=%s | Duracion=%d ms | Dir=%s | Cmd=%s",
                    resultado.estado(),
                    resultado.getPidTexto(),
                    resultado.getCodigoSalidaTexto(),
                    resultado.duracionMs(),
                    resultado.directorioTrabajo(),
                    resultado.comandoTexto()
            ));
        }
    }

    /*Devuelve una copia de lectura del historial de ejecuciones de esta sesion.*/
    public List<ResultadoProceso> getHistorial() {
        synchronized (historial) {
            return new ArrayList<>(historial);
        }
    }

    /*Aplica la secuencia de cancelacion del Modulo 03 (M3.3): notifica, llama a {@code destroy()}, espera brevemente y si continua vivo aplica {@code destroyForcibly()} y espera confirmacion.*/
    public boolean aplicarProtocoloCancelacion(Process proceso, boolean mostrarTrazas) {
        if (!proceso.isAlive()) {
            return false;
        }
        if (mostrarTrazas) {
            System.out.println("  [M3.3] Tiempo maximo superado. El proceso sigue ejecutandose (isAlive=true).");
            System.out.println("  [M3.3] Solicitando terminacion ordenada mediante destroy()...");
        }
        proceso.destroy();

        boolean terminadoTrasDestroy = false;
        try {
            terminadoTrasDestroy = proceso.waitFor(1, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        boolean forzosa = false;
        if (!terminadoTrasDestroy && proceso.isAlive()) {
            forzosa = true;
            if (mostrarTrazas) {
                System.out.println("  [M3.3] El proceso continua activo. Aplicando destroyForcibly()...");
            }
            proceso.destroyForcibly();
        }

        try {
            proceso.waitFor();
            if (mostrarTrazas) {
                System.out.println("  [M3.3] Terminacion confirmada (isAlive=" + proceso.isAlive() + ").");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return forzosa;
    }

    /*Construye de forma multiplataforma el comando necesario para invocar una clase Java del propio proyecto en un subproceso JVM independiente.*/
    public static List<String> construirComandoJava(String nombreCompletoClase, List<String> argumentos) {
        SistemaOperativo os = SistemaOperativo.detectarActual();
        String ejecutableJava = Path.of(
                System.getProperty("java.home"),
                "bin",
                os == SistemaOperativo.WINDOWS ? "java.exe" : "java"
        ).toAbsolutePath().normalize().toString();

        String classpath = System.getProperty("java.class.path");
        if (classpath == null || classpath.isBlank()) {
            classpath = ".";
        }

        List<String> comando = new ArrayList<>();
        comando.add(ejecutableJava);
        comando.add("-Dfile.encoding=UTF-8");
        comando.add("-cp");
        comando.add(classpath);
        comando.add(nombreCompletoClase);
        if (argumentos != null) {
            comando.addAll(argumentos);
        }
        return Collections.unmodifiableList(comando);
    }

    private ProcessBuilder crearProcessBuilder(ConfiguracionProceso config) {
        ProcessBuilder pb = new ProcessBuilder(config.getComando());

        if (config.getDirectorioTrabajo() != null) {
            Path dir = ValidadorRutas.validarDirectorioExistente(config.getDirectorioTrabajo().toString());
            pb.directory(dir.toFile());
        }

        if (config.isHeredarConsola()) {
            pb.inheritIO();
            return pb;
        }

        if (config.isCombinarFlujos()) {
            pb.redirectErrorStream(true);
        }

        if (config.getFicheroSalida() != null) {
            asegurarPadre(config.getFicheroSalida());
            if (config.isAnexarSalida()) {
                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(config.getFicheroSalida().toFile()));
            } else {
                pb.redirectOutput(ProcessBuilder.Redirect.to(config.getFicheroSalida().toFile()));
            }
        }

        if (config.getFicheroError() != null && !config.isCombinarFlujos()) {
            asegurarPadre(config.getFicheroError());
            pb.redirectError(ProcessBuilder.Redirect.to(config.getFicheroError().toFile()));
        }

        return pb;
    }

    private void asegurarPadre(Path fichero) {
        Path padre = fichero.toAbsolutePath().normalize().getParent();
        if (padre != null) {
            try {
                ValidadorRutas.asegurarDirectorio(padre);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo preparar el directorio del fichero: " + fichero, e);
            }
        }
    }

    private Long obtenerPidSeguro(Process proceso) {
        try {
            return proceso.pid();
        } catch (UnsupportedOperationException e) {
            return null;
        }
    }

    private CapturaFlujos iniciarCapturaFlujos(Process proceso, ConfiguracionProceso config) {
        if (config.isHeredarConsola()) {
            return new CapturaFlujos(null, null);
        }

        Thread hiloStdout = null;
        StringBuilder bufferStdout = new StringBuilder();
        if (config.getFicheroSalida() == null) {
            hiloStdout = iniciarHiloLector(proceso.getInputStream(), bufferStdout, "gmm-stdout-reader");
        }

        Thread hiloStderr = null;
        StringBuilder bufferStderr = new StringBuilder();
        if (!config.isCombinarFlujos() && config.getFicheroError() == null) {
            hiloStderr = iniciarHiloLector(proceso.getErrorStream(), bufferStderr, "gmm-stderr-reader");
        }

        return new CapturaFlujos(
                new LectorAsociado(hiloStdout, bufferStdout),
                new LectorAsociado(hiloStderr, bufferStderr)
        );
    }

    private Thread iniciarHiloLector(InputStream stream, StringBuilder destino, String nombreHilo) {
        Thread hilo = new Thread(() -> {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = br.readLine()) != null) {
                    synchronized (destino) {
                        destino.append(linea).append(System.lineSeparator());
                    }
                }
            } catch (IOException ignored) {
                // El flujo puede cerrarse si el proceso se cancela bruscamente.
            }
        }, nombreHilo);
        hilo.setDaemon(true);
        hilo.start();
        return hilo;
    }

    private record LectorAsociado(Thread hilo, StringBuilder buffer) {
    }

    private static final class CapturaFlujos {
        private final LectorAsociado stdout;
        private final LectorAsociado stderr;

        private CapturaFlujos(LectorAsociado stdout, LectorAsociado stderr) {
            this.stdout = stdout;
            this.stderr = stderr;
        }

        private void esperarLectores(long timeoutMs) {
            unir(stdout, timeoutMs);
            unir(stderr, timeoutMs);
        }

        private void unir(LectorAsociado lector, long timeoutMs) {
            if (lector != null && lector.hilo() != null) {
                try {
                    lector.hilo().join(timeoutMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        private String getStdout() {
            if (stdout == null) {
                return "";
            }
            synchronized (stdout.buffer()) {
                return stdout.buffer().toString();
            }
        }

        private String getStderr() {
            if (stderr == null) {
                return "";
            }
            synchronized (stderr.buffer()) {
                return stderr.buffer().toString();
            }
        }
    }
}
