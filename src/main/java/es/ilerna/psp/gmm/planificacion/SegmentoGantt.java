package es.ilerna.psp.gmm.planificacion;

/* Segmento continuo dentro del diagrama de Gantt de CPU (M7.4).*/
public record SegmentoGantt(
        String etiqueta,
        int inicio,
        int fin,
        boolean cpuInactiva,
        boolean interrumpidoAlFinal,
        boolean reanudacion
) {
    public int getDuracion() {
        return fin - inicio;
    }
}
