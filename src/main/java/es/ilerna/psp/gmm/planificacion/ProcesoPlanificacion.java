package es.ilerna.psp.gmm.planificacion;

import java.util.Comparator;

/** Definicion inmutable de un proceso para el simulador de planificacion de CPU (M7.1).
 * Valida que el identificador no este vacio, que el tiempo de llegada sea mayor o igual que 0, que la rafaga de CPU sea estrictamente positiva y que la prioridad sea mayor o igual que 1 (donde 1 representa la prioridad mas alta).*/
public final class ProcesoPlanificacion {

    /*Criterio estable de desempate (M7.2): orden de llegada y, despues, identificador con ordenacion natural (ej. P2 antes que P10).*/
    public static final Comparator<ProcesoPlanificacion> COMPARADOR_LLEGADA_E_ID =
            Comparator.comparingInt(ProcesoPlanificacion::getTiempoLlegada)
                    .thenComparing(ProcesoPlanificacion::getId, ProcesoPlanificacion::compararIdsNatural);

    private final String id;
    private final int tiempoLlegada;
    private final int rafagaCpu;
    private final int prioridad;

    public ProcesoPlanificacion(String id, int tiempoLlegada, int rafagaCpu) {
        this(id, tiempoLlegada, rafagaCpu, 1);
    }

    public ProcesoPlanificacion(String id, int tiempoLlegada, int rafagaCpu, int prioridad) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador del proceso no puede estar vacio.");
        }
        if (tiempoLlegada < 0) {
            throw new IllegalArgumentException("El tiempo de llegada no puede ser negativo (" + id + ").");
        }
        if (rafagaCpu <= 0) {
            throw new IllegalArgumentException("La rafaga de CPU debe ser mayor que cero (" + id + ").");
        }
        if (prioridad < 1) {
            throw new IllegalArgumentException("La prioridad debe ser >= 1, siendo 1 la mas alta (" + id + ").");
        }
        this.id = id.trim();
        this.tiempoLlegada = tiempoLlegada;
        this.rafagaCpu = rafagaCpu;
        this.prioridad = prioridad;
    }

    public String getId() {
        return id;
    }

    public int getTiempoLlegada() {
        return tiempoLlegada;
    }

    public int getRafagaCpu() {
        return rafagaCpu;
    }

    public int getPrioridad() {
        return prioridad;
    }

    /*Compara identificadores de forma natural para que {@code P2} preceda a {@code P10}.*/
    public static int compararIdsNatural(String a, String b) {
        String prefA = a.replaceAll("\\d+$", "");
        String prefB = b.replaceAll("\\d+$", "");
        int cmpPref = prefA.compareToIgnoreCase(prefB);
        if (cmpPref != 0) {
            return cmpPref;
        }
        String numA = a.substring(prefA.length());
        String numB = b.substring(prefB.length());
        if (!numA.isEmpty() && !numB.isEmpty()) {
            try {
                int cmpNum = Integer.compare(Integer.parseInt(numA), Integer.parseInt(numB));
                if (cmpNum != 0) {
                    return cmpNum;
                }
            } catch (NumberFormatException ignored) {
                // Respaldo lexicografico si excede int
            }
        }
        return a.compareToIgnoreCase(b);
    }
}
