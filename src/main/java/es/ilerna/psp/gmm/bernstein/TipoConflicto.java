package es.ilerna.psp.gmm.bernstein;

/**
 * Tipos de conflictos de datos detectados al incumplirse las condiciones de Bernstein.
 */
public enum TipoConflicto {
    RAW("RAW (Read After Write)", "E(Pi) n L(Pj) = vacio"),
    WAR("WAR (Write After Read)", "L(Pi) n E(Pj) = vacio"),
    WAW("WAW (Write After Write)", "E(Pi) n E(Pj) = vacio");

    private final String descripcion;
    private final String condicionBernstein;

    TipoConflicto(String descripcion, String condicionBernstein) {
        this.descripcion = descripcion;
        this.condicionBernstein = condicionBernstein;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getCondicionBernstein() {
        return condicionBernstein;
    }
}
