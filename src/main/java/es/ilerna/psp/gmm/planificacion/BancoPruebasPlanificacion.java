package es.ilerna.psp.gmm.planificacion;

import es.ilerna.psp.gmm.util.GestorLogs;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**Banco de pruebas oficial del Modulo 07 (8 casos obligatorios del enunciado mas 2 pruebas propias: una con intervalos de CPU inactiva y otra con llegadas simultaneas).*/
public class BancoPruebasPlanificacion {

    /**
     * Definicion de un caso del banco de pruebas.
     */
    public record CasoPrueba(
            String codigo,
            String titulo,
            String objetivo,
            AlgoritmoPlanificacion algoritmoPrincipal,
            AlgoritmoPlanificacion algoritmoComparacion,
            Integer quantum,
            List<ProcesoPlanificacion> procesos
    ) {
    }

    private final SimuladorCPU simulador;

    public BancoPruebasPlanificacion(SimuladorCPU simulador) {
        this.simulador = simulador;
    }

    /*Devuelve la lista completa de los 10 casos (01..08 oficiales + 09..10 propios).*/

    public List<CasoPrueba> obtenerCasos() {
        return List.of(
                new CasoPrueba(
                        "01",
                        "FCFS basico",
                        "Calcular Gantt, esperas y retornos",
                        AlgoritmoPlanificacion.FCFS,
                        null,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 4),
                                new ProcesoPlanificacion("P2", 1, 3),
                                new ProcesoPlanificacion("P3", 2, 2),
                                new ProcesoPlanificacion("P4", 3, 1)
                        )
                ),
                new CasoPrueba(
                        "02",
                        "SJF frente a FCFS",
                        "Comparar espera media con FCFS",
                        AlgoritmoPlanificacion.SJF,
                        AlgoritmoPlanificacion.FCFS,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 7),
                                new ProcesoPlanificacion("P2", 2, 4),
                                new ProcesoPlanificacion("P3", 4, 1),
                                new ProcesoPlanificacion("P4", 5, 4)
                        )
                ),
                new CasoPrueba(
                        "03",
                        "Round Robin q=2",
                        "Comprobar los turnos y la espera media",
                        AlgoritmoPlanificacion.ROUND_ROBIN,
                        null,
                        2,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 5),
                                new ProcesoPlanificacion("P2", 1, 4),
                                new ProcesoPlanificacion("P3", 2, 2)
                        )
                ),
                new CasoPrueba(
                        "04",
                        "Prioridades sin expropiacion",
                        "Comprobar el orden de ejecucion",
                        AlgoritmoPlanificacion.PRIORIDAD_NO_EXPROPIATIVA,
                        null,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 4, 3),
                                new ProcesoPlanificacion("P2", 1, 3, 1),
                                new ProcesoPlanificacion("P3", 2, 1, 4),
                                new ProcesoPlanificacion("P4", 3, 2, 2)
                        )
                ),
                new CasoPrueba(
                        "05",
                        "Prioridades con expropiacion",
                        "Verificar las interrupciones",
                        AlgoritmoPlanificacion.PRIORIDAD_EXPROPIATIVA,
                        null,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 7, 3),
                                new ProcesoPlanificacion("P2", 2, 4, 1),
                                new ProcesoPlanificacion("P3", 4, 3, 2)
                        )
                ),
                new CasoPrueba(
                        "06",
                        "Round Robin q=3",
                        "Calcular Gantt y tiempos de espera",
                        AlgoritmoPlanificacion.ROUND_ROBIN,
                        null,
                        3,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 9),
                                new ProcesoPlanificacion("P2", 1, 5),
                                new ProcesoPlanificacion("P3", 2, 3),
                                new ProcesoPlanificacion("P4", 3, 5)
                        )
                ),
                new CasoPrueba(
                        "07",
                        "FCFS frente a SJF (llegadas tardias)",
                        "Analizar las llegadas tardias",
                        AlgoritmoPlanificacion.SJF,
                        AlgoritmoPlanificacion.FCFS,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 6),
                                new ProcesoPlanificacion("P2", 5, 2),
                                new ProcesoPlanificacion("P3", 6, 1)
                        )
                ),
                new CasoPrueba(
                        "08",
                        "SRTF",
                        "Analizar las interrupciones y el tiempo medio de espera",
                        AlgoritmoPlanificacion.SRTF,
                        null,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 10),
                                new ProcesoPlanificacion("P2", 1, 4),
                                new ProcesoPlanificacion("P3", 2, 2),
                                new ProcesoPlanificacion("P4", 6, 1)
                        )
                ),
                new CasoPrueba(
                        "09",
                        "Prueba propia 1: Intervalos de CPU inactiva",
                        "Verificar huecos IDLE entre rafagas distanciadas",
                        AlgoritmoPlanificacion.FCFS,
                        AlgoritmoPlanificacion.SRTF,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 3),
                                new ProcesoPlanificacion("P2", 5, 4),
                                new ProcesoPlanificacion("P3", 11, 2)
                        )
                ),
                new CasoPrueba(
                        "10",
                        "Prueba propia 2: Llegadas simultaneas",
                        "Verificar reglas de desempate por ID y prioridad cuando todos llegan en t=0",
                        AlgoritmoPlanificacion.PRIORIDAD_NO_EXPROPIATIVA,
                        AlgoritmoPlanificacion.SJF,
                        null,
                        List.of(
                                new ProcesoPlanificacion("P1", 0, 6, 3),
                                new ProcesoPlanificacion("P2", 0, 3, 1),
                                new ProcesoPlanificacion("P3", 0, 4, 2),
                                new ProcesoPlanificacion("P4", 0, 2, 2)
                        )
                )
        );
    }

    /*Ejecuta un caso del banco de pruebas y devuelve su informe completo en texto.*/
    public String ejecutarCasoComoTexto(CasoPrueba caso) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================").append(System.lineSeparator());
        sb.append(String.format("PRUEBA %s | %s%n", caso.codigo(), caso.titulo()));
        sb.append("Objetivo: ").append(caso.objetivo()).append(System.lineSeparator());
        sb.append("Procesos: ");
        for (ProcesoPlanificacion p : caso.procesos()) {
            sb.append(String.format("%s(t=%d,r=%d,p=%d) ",
                    p.getId(), p.getTiempoLlegada(), p.getRafagaCpu(), p.getPrioridad()));
        }
        sb.append(System.lineSeparator());
        sb.append("================================================================================").append(System.lineSeparator());

        ResultadoPlanificacion principal = simulador.simular(
                caso.procesos(), caso.algoritmoPrincipal(), caso.quantum());
        sb.append(principal.formatearInforme());

        if (caso.algoritmoComparacion() != null) {
            ResultadoPlanificacion comp = simulador.simular(
                    caso.procesos(), caso.algoritmoComparacion(), caso.quantum());
            sb.append(System.lineSeparator()).append("--- Comparacion directa solicitada ---").append(System.lineSeparator());
            sb.append(comp.formatearInforme());
        }

        return sb.toString();
    }

    /* Exporta los ficheros de entrada en {@code dirDatos} y los resultados de los diez casos en {@code dirEvidencias} en formato UTF-8.*/
    public void exportarTodo(Path dirDatos, Path dirEvidencias) throws IOException {
        StringBuilder consolidado = new StringBuilder();
        for (CasoPrueba caso : obtenerCasos()) {
            StringBuilder entrada = new StringBuilder();
            entrada.append("# Prueba ").append(caso.codigo()).append(" - ").append(caso.titulo()).append(System.lineSeparator());
            entrada.append("# Formato: ID;llegada;rafaga;prioridad").append(System.lineSeparator());
            for (ProcesoPlanificacion p : caso.procesos()) {
                entrada.append(String.format("%s;%d;%d;%d%n",
                        p.getId(), p.getTiempoLlegada(), p.getRafagaCpu(), p.getPrioridad()));
            }
            GestorLogs.guardarTextoUtf8(dirDatos, "prueba_" + caso.codigo() + ".csv", entrada.toString());

            String reporte = ejecutarCasoComoTexto(caso);
            GestorLogs.guardarTextoUtf8(dirEvidencias, "planificacion_prueba_" + caso.codigo() + ".txt", reporte);
            consolidado.append(reporte).append(System.lineSeparator());
        }
        GestorLogs.guardarTextoUtf8(dirEvidencias, "planificacion_banco_completo.txt", consolidado.toString());
    }
}
