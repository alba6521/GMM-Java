package es.ilerna.psp.gmm.procesos;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/* Registro estructurado con toda la informacion resultante de la ejecucion de un subproceso.*/
public record ResultadoProceso(
        Long pid,
        String comandoTexto,
        String directorioTrabajo,
        Instant inicio,
        Instant fin,
        long duracionMs,
        Integer codigoSalida,
        EstadoProceso estado,
        String salidaEstandar,
        String salidaError,
        String mensajeError,
        boolean cancelacionForzosa
) {

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    /*Formatea la hora de inicio para su visualizacion en historiales.*/
    public String getInicioFormateado() {
        return inicio != null ? FORMATO_HORA.format(inicio) : "N/A";
    }

    /*Formatea la hora de finalizacion para su visualizacion en historiales.*/
    public String getFinFormateado() {
        return fin != null ? FORMATO_HORA.format(fin) : "N/A";
    }

    /*Devuelve el PID como texto o {@code N/A} si no pudo obtenerse.*/
    public String getPidTexto() {
        return pid != null ? String.valueOf(pid) : "N/A";
    }

    /*Devuelve el codigo de salida como texto o {@code N/A} si no existe.*/
    public String getCodigoSalidaTexto() {
        return codigoSalida != null ? String.valueOf(codigoSalida) : "N/A";
    }
}
