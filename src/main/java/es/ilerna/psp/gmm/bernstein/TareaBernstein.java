package es.ilerna.psp.gmm.bernstein;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/* Representa una tarea o instruccion dentro del analizador de Bernstein, con su conjunto de variables leidas {@code L(P)} y escritas {@code E(P)}. */
public final class TareaBernstein {

    private final String id;
    private final Set<String> variablesLectura;
    private final Set<String> variablesEscritura;

    /* Crea una tarea validando su identificador y normalizando sus conjuntos.*/
    public TareaBernstein(String id, Set<String> variablesLectura, Set<String> variablesEscritura) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador de la tarea no puede estar vacio.");
        }
        this.id = id.trim();
        this.variablesLectura = Collections.unmodifiableSet(new LinkedHashSet<>(
                variablesLectura == null ? Set.of() : variablesLectura));
        this.variablesEscritura = Collections.unmodifiableSet(new LinkedHashSet<>(
                variablesEscritura == null ? Set.of() : variablesEscritura));
    }

    public String getId() {
        return id;
    }

    public Set<String> getVariablesLectura() {
        return variablesLectura;
    }

    public Set<String> getVariablesEscritura() {
        return variablesEscritura;
    }

    @Override
    public String toString() {
        return String.format("%s | L(%s)=%s | E(%s)=%s", id, id, variablesLectura, id, variablesEscritura);
    }
}
