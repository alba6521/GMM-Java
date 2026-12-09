package es.ilerna.psp.gmm.entorno;

import es.ilerna.psp.gmm.util.SistemaOperativo;

import java.util.LinkedHashMap;
import java.util.Map;

/*Logica de negocio del Modulo 01: recopila propiedades del sistema, metricas de la JVM y variables de entorno mediante {@code ProcessBuilder.environment()}.*/
public class MonitorSistema {

    private static final String NO_DISPONIBLE = "(no disponible)";

    /*Genera un informe completo del entorno actual sin lanzar errores si alguna propiedad o variable de entorno no esta definida.*/
    public InformeSistema recopilarInforme() {
        String osNombre = leerPropiedad("os.name");
        SistemaOperativo tipo = SistemaOperativo.desdeNombre(osNombre);

        Runtime runtime = Runtime.getRuntime();
        Map<String, String> entorno = new ProcessBuilder().environment();
        Map<String, String> variablesSeleccionadas = extraerVariablesRelevantes(entorno, tipo);

        return new InformeSistema(
                tipo,
                osNombre,
                leerPropiedad("os.version"),
                leerPropiedad("os.arch"),
                leerPropiedad("java.version"),
                leerPropiedad("java.vendor"),
                leerPropiedad("user.dir"),
                leerPropiedad("user.home"),
                leerPropiedad("java.io.tmpdir"),
                runtime.availableProcessors(),
                runtime.totalMemory(),
                runtime.freeMemory(),
                runtime.maxMemory(),
                variablesSeleccionadas
        );
    }

    private String leerPropiedad(String clave) {
        String valor = System.getProperty(clave);
        return (valor == null || valor.isBlank()) ? NO_DISPONIBLE : valor;
    }

    private Map<String, String> extraerVariablesRelevantes(Map<String, String> entorno, SistemaOperativo tipo) {
        Map<String, String> resultado = new LinkedHashMap<>();
        resultado.put("PATH", buscarVariableInsensible(entorno, "PATH"));
        resultado.put("JAVA_HOME", buscarVariableInsensible(entorno, "JAVA_HOME"));

        if (tipo == SistemaOperativo.WINDOWS) {
            resultado.put("TEMP", buscarVariableInsensible(entorno, "TEMP"));
            resultado.put("TMP", buscarVariableInsensible(entorno, "TMP"));
            resultado.put("USERPROFILE", buscarVariableInsensible(entorno, "USERPROFILE"));
        } else if (tipo == SistemaOperativo.LINUX) {
            resultado.put("HOME", buscarVariableInsensible(entorno, "HOME"));
            resultado.put("SHELL", buscarVariableInsensible(entorno, "SHELL"));
            resultado.put("USER", buscarVariableInsensible(entorno, "USER"));
        } else {
            resultado.put("HOME", buscarVariableInsensible(entorno, "HOME"));
            resultado.put("TEMP", buscarVariableInsensible(entorno, "TEMP"));
            resultado.put("TMP", buscarVariableInsensible(entorno, "TMP"));
        }
        return resultado;
    }

    private String buscarVariableInsensible(Map<String, String> entorno, String nombre) {
        if (entorno == null) {
            return NO_DISPONIBLE;
        }
        String directo = entorno.get(nombre);
        if (directo != null && !directo.isBlank()) {
            return directo;
        }
        for (Map.Entry<String, String> entry : entorno.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(nombre)) {
                String valor = entry.getValue();
                return (valor == null || valor.isBlank()) ? NO_DISPONIBLE : valor;
            }
        }
        return NO_DISPONIBLE;
    }

    /* Formatea bytes en megabytes con dos decimales para presentacion legible.*/
    public static String formatearMiB(long bytes) {
        if (bytes == Long.MAX_VALUE) {
            return "Sin limite definido";
        }
        double mib = bytes / (1024.0 * 1024.0);
        return String.format("%.2f MiB (%d bytes)", mib, bytes);
    }
}
