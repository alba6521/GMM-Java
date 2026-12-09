package es.ilerna.psp.gmm.comunicacion;

import es.ilerna.psp.gmm.procesos.ConfiguracionProceso;
import es.ilerna.psp.gmm.procesos.EjecutorProcesos;
import es.ilerna.psp.gmm.procesos.ResultadoProceso;
import es.ilerna.psp.gmm.util.GestorLogs;
import es.ilerna.psp.gmm.util.ValidadorRutas;
import es.ilerna.psp.gmm.worker.ClaseAuxiliarDemo;
import es.ilerna.psp.gmm.worker.EcoLector;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**Logica de negocio del Modulo 04 (Gestion de entrada, salida y registros).
 * Demuestra la captura de {@code stdout} y {@code stderr}, la combinacion
 * mediante {@code redirectErrorStream(true)}, la redireccion a ficheros en
 * modo sobrescritura/anexion/errores independientes, la comunicacion
 * bidireccional padre-hijo con {@link EcoLector} y la herencia de consola con
 * {@code inheritIO()}.
 */
public class GestorFlujos {

    private final EjecutorProcesos ejecutor;
    private final GestorLogs gestorLogs;

    public GestorFlujos(EjecutorProcesos ejecutor, GestorLogs gestorLogs) {
        this.ejecutor = ejecutor;
        this.gestorLogs = gestorLogs;
    }

    /** M4.1: Captura de salida estandar mediante {@code getInputStream()},
     * {@code InputStreamReader} y {@code BufferedReader} en UTF-8.
     *@return texto capturado desde stdout
     */
    public String demostrarCapturaStdout() {
        List<String> cmd = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--ok", "M4.1-captura-stdout")
        );
        ResultadoProceso res = ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmd)
                        .timeoutSegundos(10L)
                        .build()
        );
        gestorLogs.registrar("MODULO_04", "M4.1 Captura stdout finalizada (estado=" + res.estado() + ").");
        return res.salidaEstandar();
    }

    /** M4.2: Captura de errores con {@code getErrorStream()} ejecutando un
     * proceso secundario que produce un error controlado.*/
    public ResultadoProceso demostrarCapturaErrores() {
        List<String> cmd = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--error-controlado")
        );
        ResultadoProceso res = ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmd)
                        .timeoutSegundos(10L)
                        .build()
        );
        gestorLogs.registrar("MODULO_04", "M4.2 Captura stderr finalizada (salida=" + res.getCodigoSalidaTexto() + ").");
        return res;
    }

    /**M4.3: Combinacion de salida estandar y error mediante {@code redirectErrorStream(true)}. */
    public ResultadoProceso demostrarCombinacionFlujos() {
        List<String> cmd = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--flujos-mixtos")
        );
        ResultadoProceso res = ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmd)
                        .combinarFlujos(true)
                        .timeoutSegundos(10L)
                        .build()
        );
        gestorLogs.registrar("MODULO_04", "M4.3 redirectErrorStream(true) ejecutado.");
        return res;
    }

    /** M4.4: Registro en ficheros en tres modos: sobrescritura, anexion y fichero independiente de errores.*/
    public ResumenFicherosM4 demostrarRegistroEnFicheros(Path directorioLogs) throws IOException {
        Path dir = ValidadorRutas.asegurarDirectorio(directorioLogs);
        Path ficheroSalida = dir.resolve("m4_salida.txt");
        Path ficheroErrores = dir.resolve("m4_errores.txt");

        List<String> cmd1 = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--ok", "Primera escritura (sobrescritura)")
        );
        ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmd1)
                        .ficheroSalida(ficheroSalida, false)
                        .ficheroError(ficheroErrores)
                        .timeoutSegundos(10L)
                        .build()
        );

        List<String> cmd2 = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--ok", "Segunda escritura (anexion)")
        );
        ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmd2)
                        .ficheroSalida(ficheroSalida, true)
                        .timeoutSegundos(10L)
                        .build()
        );

        List<String> cmdError = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--error-controlado")
        );
        ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmdError)
                        .ficheroSalida(ficheroSalida, true)
                        .ficheroError(ficheroErrores)
                        .timeoutSegundos(10L)
                        .build()
        );

        String contenidoSalida = Files.exists(ficheroSalida)
                ? Files.readString(ficheroSalida, StandardCharsets.UTF_8) : "";
        String contenidoErrores = Files.exists(ficheroErrores)
                ? Files.readString(ficheroErrores, StandardCharsets.UTF_8) : "";

        gestorLogs.registrar("MODULO_04", "M4.4 Registro en ficheros completado en " + dir);
        return new ResumenFicherosM4(ficheroSalida, ficheroErrores, contenidoSalida, contenidoErrores);
    }

    /** M4.5: Comunicacion bidireccional padre-hijo con {@link EcoLector} enviando las lineas indicadas mediante {@code getOutputStream()} y {@link PrintWriter}, y recogiendo las respuestas mediante {@code getInputStream()}.*/
    public List<String> comunicarConEcoLector(List<String> mensajes, boolean enviarFinExplicito) throws IOException {
        List<String> cmd = EjecutorProcesos.construirComandoJava(EcoLector.class.getName(), List.of());
        ConfiguracionProceso config = ConfiguracionProceso.builder(cmd)
                .combinarFlujos(true)
                .build();

        Process proceso = ejecutor.iniciarProceso(config);
        List<String> respuestas = new ArrayList<>();

        try (PrintWriter escritorHijo = new PrintWriter(
                new OutputStreamWriter(proceso.getOutputStream(), StandardCharsets.UTF_8), true);
             BufferedReader lectorHijo = new BufferedReader(
                     new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8))) {

            // Leer saludo inicial del proceso hijo
            String saludo = lectorHijo.readLine();
            if (saludo != null) {
                respuestas.add(saludo);
            }

            for (String msg : mensajes) {
                escritorHijo.println(msg);
                escritorHijo.flush();
                String eco = lectorHijo.readLine();
                if (eco != null) {
                    respuestas.add(eco);
                }
            }

            if (enviarFinExplicito) {
                escritorHijo.println("FIN");
                escritorHijo.flush();
                String despedida = lectorHijo.readLine();
                if (despedida != null) {
                    respuestas.add(despedida);
                }
            }
        }

        try {
            boolean termino = proceso.waitFor(5, TimeUnit.SECONDS);
            if (!termino) {
                ejecutor.aplicarProtocoloCancelacion(proceso, false);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ejecutor.aplicarProtocoloCancelacion(proceso, false);
        }

        gestorLogs.registrar("MODULO_04", "M4.5 Comunicacion con EcoLector completada (" + mensajes.size() + " mensajes).");
        return respuestas;
    }

    /** M4.6: Demostracion independiente de herencia de consola mediante {@code ProcessBuilder.inheritIO()}. Se ejecuta separado de otras redirecciones incompatibles.*/
    public ResultadoProceso demostrarHerenciaConsola() {
        List<String> cmd = EjecutorProcesos.construirComandoJava(
                ClaseAuxiliarDemo.class.getName(),
                List.of("--ok", "M4.6-inheritIO-directo-a-consola")
        );
        ResultadoProceso res = ejecutor.ejecutar(
                ConfiguracionProceso.builder(cmd)
                        .heredarConsola(true)
                        .timeoutSegundos(10L)
                        .build()
        );
        gestorLogs.registrar("MODULO_04", "M4.6 inheritIO() ejecutado (estado=" + res.estado() + ").");
        return res;
    }

    /**Resultado resumido de las pruebas de escritura en fichero de M4.4.*/
    public record ResumenFicherosM4(
            Path ficheroSalida,
            Path ficheroErrores,
            String contenidoSalida,
            String contenidoErrores
    ) {
    }
}
