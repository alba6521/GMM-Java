package es.ilerna.psp.gmm.bernstein;

import java.util.Set;

/* Detalle de un conflicto de dependencia entre dos tareas {@code (Pi, Pj)}.*/
public record ConflictoBernstein(
        String idOrigen,
        String idDestino,
        TipoConflicto tipo,
        Set<String> variablesEnConflicto
) {
}
