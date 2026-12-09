package es.ilerna.psp.gmm.procesos;

/*Estados finales posibles tras la ejecucion o intento de ejecucion de un proceso. */
public enum EstadoProceso {
    COMPLETADO("Completado"),
    ERROR("Error"),
    TIMEOUT("Timeout"),
    CANCELADO("Cancelado"),
    NO_INICIADO("No iniciado");

    private final String etiqueta;

    EstadoProceso(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
