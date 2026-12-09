package es.ilerna.psp.gmm.planificacion;

/*Metricas calculadas para un proceso al finalizar la simulacion (M7.3). */
public record MetricasProceso(
        ProcesoPlanificacion proceso,
        int primeraEjecucion,
        int finalizacion,
        int tiempoRetorno,
        int tiempoEspera,
        int tiempoPrimeraRespuesta
) {
}
