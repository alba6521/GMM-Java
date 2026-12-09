package es.ilerna.psp.gmm.procesos;

import es.ilerna.psp.gmm.util.SistemaOperativo;
import es.ilerna.psp.gmm.worker.ClaseAuxiliarDemo;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**Logica de negocio del Modulo 03 (Control del ciclo de vida de los procesos).
 * Ejecuta una bateria de al menos seis pruebas que cubren finalizacion correcta con {@code waitFor()}, espera limitada {@code waitFor(timeout, TimeUnit.SECONDS)},
 * comprobacion de finalizacion antes de {@code exitValue()}, cancelacion con {@code destroy()} / {@code destroyForcibly()}, ejecutable inexistente y terminacion mediante {@code System.exit(n)}.*/
public class BateriaCicloVida {

    private final EjecutorProcesos ejecutor;

    public BateriaCicloVida(EjecutorProcesos ejecutor) {
        this.ejecutor = ejecutor;
    }

    /*Ejecuta la bateria completa de seis casos del Modulo 03 y devuelve los resultados registrados en orden.*/
    public List<ResultadoProceso> ejecutarBateriaCompleta(Path directorioTrabajo) {
        List<ResultadoProceso> resultados = new ArrayList<>();
        SistemaOperativo os = SistemaOperativo.detectarActual();

        System.out.println("\n[Caso 1/6] Proceso de sistema con finalizacion correcta (waitFor() sin limite)...");
        List<String> cmdHost = os.esSoportado() ? List.of("hostname") : List.of("java", "-version");
        resultados.add(ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmdHost)
                        .directorioTrabajo(directorioTrabajo)
                        .combinarFlujos(true)
                        .mostrarTrazasCicloVida(true)
                        .build()
        ));

        System.out.println("\n[Caso 2/6] Programa Java auxiliar con finalizacion correcta (codigo 0)...");
        resultados.add(ejecutor.ejecutar(
                ConfiguracionProceso.builder(
                                EjecutorProcesos.construirComandoJava(
                                        ClaseAuxiliarDemo.class.getName(),
                                        List.of("--ok", "bateria-m3")
                                )
                        )
                        .directorioTrabajo(directorioTrabajo)
                        .timeoutSegundos(10L)
                        .mostrarTrazasCicloVida(true)
                        .build()
        ));

        System.out.println("\n[Caso 3/6] Ejecutable inexistente (gestion de fallo al iniciar)...");
        resultados.add(ejecutor.ejecutar(
                ConfiguracionProceso.builder(List.of("ejecutable_inexistente_gmm_test"))
                        .directorioTrabajo(directorioTrabajo)
                        .mostrarTrazasCicloVida(true)
                        .build()
        ));

        System.out.println("\n[Caso 4/6] Proceso de sistema que devuelve codigo de salida distinto de cero...");
        List<String> cmdError = os == SistemaOperativo.WINDOWS
                ? List.of("cmd.exe", "/c", "exit", "2")
                : List.of("sh", "-c", "exit 2");
        resultados.add(ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmdError)
                        .directorioTrabajo(directorioTrabajo)
                        .timeoutSegundos(10L)
                        .mostrarTrazasCicloVida(true)
                        .build()
        ));

        System.out.println("\n[Caso 5/6] Proceso que supera el tiempo maximo (timeout=2s -> destroy / destroyForcibly)...");
        resultados.add(ejecutor.ejecutar(
                ConfiguracionProceso.builder(
                                EjecutorProcesos.construirComandoJava(
                                        ClaseAuxiliarDemo.class.getName(),
                                        List.of("--sleep", "12000")
                                )
                        )
                        .directorioTrabajo(directorioTrabajo)
                        .timeoutSegundos(2L)
                        .mostrarTrazasCicloVida(true)
                        .build()
        ));

        System.out.println("\n[Caso 6/6] Programa Java auxiliar que termina mediante System.exit(42)...");
        resultados.add(ejecutor.ejecutar(
                ConfiguracionProceso.builder(
                                EjecutorProcesos.construirComandoJava(
                                        ClaseAuxiliarDemo.class.getName(),
                                        List.of("--exit", "42")
                                )
                        )
                        .directorioTrabajo(directorioTrabajo)
                        .timeoutSegundos(10L)
                        .mostrarTrazasCicloVida(true)
                        .build()
        ));

        return resultados;
    }

    /* Demostracion explicita de cancelacion manual de un proceso activo (estado CANCELADO), verificando {@code isAlive()} antes de consultar {@code exitValue()}.*/
    public ResultadoProceso ejecutarDemoCancelacionManual(Path directorioTrabajo) {
        List<String> comando = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--sleep", "15000")
        );
        String cmdTexto = String.join(" ", comando);
        Instant inicio = Instant.now();
        long inicioNano = System.nanoTime();

        ConfiguracionProceso config = ConfiguracionProceso.builder(comando)
                .directorioTrabajo(directorioTrabajo)
                .build();

        try {
            Process proceso = ejecutor.iniciarProceso(config);
            Long pid = proceso.pid();
            System.out.println("  Proceso largo iniciado con PID=" + pid + ". Esperando 500 ms antes de cancelar...");

            boolean terminoSolo = proceso.waitFor(500, TimeUnit.MILLISECONDS);
            boolean forzosa = false;
            if (!terminoSolo && proceso.isAlive()) {
                System.out.println("  Confirmado isAlive() == true. No se invoca exitValue() todavia.");
                forzosa = ejecutor.aplicarProtocoloCancelacion(proceso, true);
            }

            Integer codigoSalida = !proceso.isAlive() ? proceso.exitValue() : null;
            Instant fin = Instant.now();
            long duracion = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioNano);

            ResultadoProceso res = new ResultadoProceso(
                    pid,
                    cmdTexto,
                    directorioTrabajo.toAbsolutePath().normalize().toString(),
                    inicio,
                    fin,
                    duracion,
                    codigoSalida,
                    EstadoProceso.CANCELADO,
                    "",
                    "",
                    "Proceso cancelado manualmente mediante protocolo destroy/destroyForcibly.",
                    forzosa
            );
            ejecutor.registrarResultado(res);
            return res;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            Instant fin = Instant.now();
            long duracion = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioNano);
            ResultadoProceso res = new ResultadoProceso(
                    null, cmdTexto, directorioTrabajo.toString(), inicio, fin, duracion,
                    null, EstadoProceso.ERROR, "", "", "Error en demo de cancelacion: " + e.getMessage(), false
            );
            ejecutor.registrarResultado(res);
            return res;
        }
    }
}
