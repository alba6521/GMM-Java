package es.ilerna.psp.gmm.planificacion;

import java.util.List;

/*Resultado completo de una simulacion de planificacion de CPU: incluye los segmentos del diagrama de Gantt, las metricas por proceso, sus medias y el numero de cambios de proceso.*/
public record ResultadoPlanificacion(
        AlgoritmoPlanificacion algoritmo,
        Integer quantum,
        List<SegmentoGantt> segmentosGantt,
        List<MetricasProceso> metricasProcesos,
        double tiempoEsperaMedio,
        double tiempoRetornoMedio,
        double tiempoRespuestaMedio,
        int cambiosProceso,
        int interrupciones
) {

    /*Devuelve el titulo descriptivo del algoritmo (incluyendo quantum en RR).*/
    public String getTituloAlgoritmo() {
        if (algoritmo == AlgoritmoPlanificacion.ROUND_ROBIN && quantum != null) {
            return algoritmo.getNombre() + " (q=" + quantum + ")";
        }
        return algoritmo.getNombre();
    }

    /* Genera un informe textual completo con diagrama de Gantt, tabla de metricas y resumen de medias, apto tanto para consola como para ficheros de evidencia.*/
    public String formatearInforme() {
        StringBuilder sb = new StringBuilder();
        sb.append("Algoritmo: ").append(getTituloAlgoritmo()).append(System.lineSeparator());
        sb.append("--------------------------------------------------------------------------------").append(System.lineSeparator());

        // Diagrama de Gantt textual
        sb.append("Diagrama de Gantt:").append(System.lineSeparator());
        StringBuilder lineaBloques = new StringBuilder("  ");
        StringBuilder lineaTiempos = new StringBuilder("  ");
        for (int i = 0; i < segmentosGantt.size(); i++) {
            SegmentoGantt seg = segmentosGantt.get(i);
            String marca = seg.cpuInactiva() ? "IDLE" : seg.etiqueta();
            if (seg.reanudacion()) {
                marca += "*";
            }
            String bloque = String.format("| %-6s ", marca);
            lineaBloques.append(bloque);
            if (i == 0) {
                lineaTiempos.append(String.format("%-9d", seg.inicio()));
            }
            lineaTiempos.append(String.format("%-9d", seg.fin()));
        }
        lineaBloques.append("|");
        sb.append(lineaBloques).append(System.lineSeparator());
        sb.append(lineaTiempos).append(System.lineSeparator());
        sb.append("  (* indica reanudacion tras interrupcion; IDLE indica CPU inactiva)").append(System.lineSeparator());

        sb.append(System.lineSeparator()).append("Detalle de intervalos:").append(System.lineSeparator());
        for (SegmentoGantt seg : segmentosGantt) {
            if (seg.cpuInactiva()) {
                sb.append(String.format("  [%2d - %2d] CPU INACTIVA (duracion=%d)%n",
                        seg.inicio(), seg.fin(), seg.getDuracion()));
            } else {
                String sufijo = "";
                if (seg.reanudacion()) {
                    sufijo += " [Reanudacion]";
                }
                if (seg.interrumpidoAlFinal()) {
                    sufijo += " [Interrumpido]";
                }
                sb.append(String.format("  [%2d - %2d] %-6s (duracion=%d)%s%n",
                        seg.inicio(), seg.fin(), seg.etiqueta(), seg.getDuracion(), sufijo));
            }
        }

        sb.append(System.lineSeparator()).append("Metricas por proceso:").append(System.lineSeparator());
        sb.append(String.format("  %-6s %-8s %-8s %-6s %-9s %-8s %-9s %-9s %-11s%n",
                "ID", "Llegada", "Rafaga", "Prio", "1a_Ejec", "Fin", "Retorno", "Espera", "Respuesta"));
        for (MetricasProceso m : metricasProcesos) {
            ProcesoPlanificacion p = m.proceso();
            sb.append(String.format("  %-6s %-8d %-8d %-6d %-9d %-8d %-9d %-9d %-11d%n",
                    p.getId(),
                    p.getTiempoLlegada(),
                    p.getRafagaCpu(),
                    p.getPrioridad(),
                    m.primeraEjecucion(),
                    m.finalizacion(),
                    m.tiempoRetorno(),
                    m.tiempoEspera(),
                    m.tiempoPrimeraRespuesta()));
        }

        sb.append(System.lineSeparator()).append("Resumen estadistico:").append(System.lineSeparator());
        sb.append(String.format("  Tiempo medio de retorno          : %.2f%n", tiempoRetornoMedio));
        sb.append(String.format("  Tiempo medio de espera           : %.2f%n", tiempoEsperaMedio));
        sb.append(String.format("  Tiempo medio de primera respuesta: %.2f%n", tiempoRespuestaMedio));
        sb.append(String.format("  Cambios de proceso               : %d (interrupciones/expropiaciones: %d)%n",
                cambiosProceso, interrupciones));
        sb.append("  Nota: T_retorno mide el tiempo total desde la llegada hasta la finalizacion,%n"
                .formatted());
        sb.append("        mientras que T_respuesta mide solo la espera hasta la primera vez que entra en CPU.%n"
                .formatted());

        return sb.toString();
    }
}
