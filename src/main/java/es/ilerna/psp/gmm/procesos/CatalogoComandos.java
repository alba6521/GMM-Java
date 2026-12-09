package es.ilerna.psp.gmm.procesos;

import es.ilerna.psp.gmm.util.SistemaOperativo;
import es.ilerna.psp.gmm.worker.ClaseAuxiliarDemo;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**Logica de negocio del Modulo 02 (Ejecutor de comandos multiplataforma). Construye comandos controlados para Windows y Linux pasando argumentos de
 * forma separada en {@link ProcessBuilder}, valida el directorio de trabajo y clasifica los distintos tipos de errores. */
public class CatalogoComandos {

    /*Operaciones controladas disponibles en el menu del Modulo 02.*/
    public enum Operacion {
        LISTAR_ARCHIVOS("Listar archivos del directorio"),
        INFO_RED("Mostrar informacion de red"),
        NOMBRE_EQUIPO("Obtener nombre del equipo"),
        VERSION_JAVA("Consultar version de Java"),
        CLASE_JAVA_AUXILIAR("Ejecutar clase Java auxiliar (ClaseAuxiliarDemo)"),
        PRUEBA_COMANDO_INEXISTENTE("Probar error: programa que no puede iniciarse"),
        PRUEBA_CODIGO_ERROR("Probar error: proceso con codigo de salida distinto de cero");

        private final String descripcion;

        Operacion(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    /*Resultado de analisis de error del Modulo 02 (M2.4).*/
    public enum CategoriaErrorM2 {
        SIN_ERROR("Ejecucion correcta (codigo 0)"),
        NO_DISPONIBLE_EN_SO("Comando o plataforma no disponible en este sistema operativo"),
        NO_PUEDE_INICIARSE("Programa que no puede iniciarse (ejecutable no encontrado o sin permisos)"),
        CODIGO_SALIDA_ERROR("Proceso iniciado correctamente pero devolvio un codigo de error");

        private final String descripcion;

        CategoriaErrorM2(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    private final EjecutorProcesos ejecutor;

    public CatalogoComandos(EjecutorProcesos ejecutor) {
        this.ejecutor = ejecutor;
    }

    /*Construye el comando especifico para la operacion y el sistema operativo actual con argumentos separados.*/
    public List<String> construirComando(Operacion operacion, SistemaOperativo os, String argumentoExtra) {
        if (!os.esSoportado() && operacion != Operacion.VERSION_JAVA && operacion != Operacion.CLASE_JAVA_AUXILIAR) {
            return List.of();
        }

        List<String> cmd = new ArrayList<>();
        String argLimpio = (argumentoExtra != null && !argumentoExtra.isBlank()) ? argumentoExtra.trim() : null;

        switch (operacion) {
            case LISTAR_ARCHIVOS -> {
                if (os == SistemaOperativo.WINDOWS) {
                    cmd.add("cmd.exe");
                    cmd.add("/c");
                    cmd.add("dir");
                    if (argLimpio != null) {
                        cmd.add(argLimpio);
                    }
                } else {
                    cmd.add("ls");
                    cmd.add("-la");
                    if (argLimpio != null) {
                        cmd.add(argLimpio);
                    }
                }
            }
            case INFO_RED -> {
                if (os == SistemaOperativo.WINDOWS) {
                    cmd.add("ipconfig");
                    if (argLimpio != null) {
                        cmd.add(argLimpio);
                    }
                } else {
                    cmd.add(seleccionarComandoRedLinux());
                    if ("ip".equals(cmd.get(0))) {
                        cmd.add("addr");
                    }
                }
            }
            case NOMBRE_EQUIPO -> cmd.add("hostname");
            case VERSION_JAVA -> {
                cmd.add("java");
                cmd.add("-version");
            }
            case CLASE_JAVA_AUXILIAR -> {
                List<String> args = new ArrayList<>();
                args.add("--ok");
                if (argLimpio != null) {
                    args.add(argLimpio);
                }
                return EjecutorProcesos.construirComandoJava(ClaseAuxiliarDemo.class.getName(), args);
            }
            case PRUEBA_COMANDO_INEXISTENTE -> {
                cmd.add("gmm_comando_inexistente_9999");
                if (argLimpio != null) {
                    cmd.add(argLimpio);
                }
            }
            case PRUEBA_CODIGO_ERROR -> {
                return EjecutorProcesos.construirComandoJava(
                        ClaseAuxiliarDemo.class.getName(),
                        List.of("--exit", "5")
                );
            }
        }
        return cmd;
    }

    /*Ejecuta una operacion controlada en el directorio de trabajo elegido.*/
    public ResultadoProceso ejecutarOperacion(Operacion operacion, Path directorioTrabajo, String argumentoExtra) {
        SistemaOperativo os = SistemaOperativo.detectarActual();
        List<String> comando = construirComando(operacion, os, argumentoExtra);

        if (comando.isEmpty()) {
            return new ResultadoProceso(
                    null,
                    "(comando no disponible en " + os.getEtiqueta() + ")",
                    directorioTrabajo.toAbsolutePath().normalize().toString(),
                    java.time.Instant.now(),
                    java.time.Instant.now(),
                    0L,
                    null,
                    EstadoProceso.NO_INICIADO,
                    "",
                    "",
                    "El sistema operativo '" + System.getProperty("os.name") + "' no esta soportado para esta operacion.",
                    false
            );
        }

        // java -version escribe en stderr en muchos JDK, por lo que combinarFlujos=true facilita mostrarlo junto.
        boolean combinar = (operacion == Operacion.VERSION_JAVA);

        ConfiguracionProceso config = ConfiguracionProceso.builder(comando)
                .directorioTrabajo(directorioTrabajo)
                .timeoutSegundos(15L)
                .combinarFlujos(combinar)
                .build();

        return ejecutor.ejecutar(config);
    }

    /*Clasifica el resultado segun los tres supuestos de error exigidos en M2.4.*/
    public CategoriaErrorM2 diagnosticarResultado(ResultadoProceso resultado, SistemaOperativo os) {
        if (!os.esSoportado() && resultado.estado() == EstadoProceso.NO_INICIADO
                && resultado.comandoTexto().contains("no disponible")) {
            return CategoriaErrorM2.NO_DISPONIBLE_EN_SO;
        }
        if (resultado.estado() == EstadoProceso.NO_INICIADO) {
            return CategoriaErrorM2.NO_PUEDE_INICIARSE;
        }
        if (resultado.estado() == EstadoProceso.ERROR) {
            return CategoriaErrorM2.CODIGO_SALIDA_ERROR;
        }
        return CategoriaErrorM2.SIN_ERROR;
    }

    private String seleccionarComandoRedLinux() {
        // Comprueba si 'ip' existe en rutas habituales de Linux; si no, recurre a 'ifconfig'.
        if (java.nio.file.Files.isExecutable(Path.of("/sbin/ip"))
                || java.nio.file.Files.isExecutable(Path.of("/usr/sbin/ip"))
                || java.nio.file.Files.isExecutable(Path.of("/bin/ip"))) {
            return "ip";
        }
        if (java.nio.file.Files.isExecutable(Path.of("/sbin/ifconfig"))
                || java.nio.file.Files.isExecutable(Path.of("/usr/sbin/ifconfig"))) {
            return "ifconfig";
        }
        return "ip";
    }
}
