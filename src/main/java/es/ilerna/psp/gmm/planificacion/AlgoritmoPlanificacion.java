package es.ilerna.psp.gmm.planificacion;

/* Algoritmos de planificacion de CPU obligatorios del Modulo 07.*/
public enum AlgoritmoPlanificacion {
    FCFS("FCFS (First-Come, First-Served)", false, false),
    SJF("SJF (Shortest Job First)", false, false),
    SRTF("SRTF (Shortest Remaining Time First)", true, false),
    ROUND_ROBIN("Round Robin", true, false),
    PRIORIDAD_NO_EXPROPIATIVA("Prioridades sin expropiacion", false, true),
    PRIORIDAD_EXPROPIATIVA("Prioridades con expropiacion", true, true);

    private final String nombre;
    private final boolean expropiativo;
    private final boolean usaPrioridad;

    AlgoritmoPlanificacion(String nombre, boolean expropiativo, boolean usaPrioridad) {
        this.nombre = nombre;
        this.expropiativo = expropiativo;
        this.usaPrioridad = usaPrioridad;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isExpropiativo() {
        return expropiativo;
    }

    public boolean isUsaPrioridad() {
        return usaPrioridad;
    }
}
