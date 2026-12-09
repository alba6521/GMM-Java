package es.ilerna.psp.gmm.bernstein;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Logica de negocio del Modulo 06 (Analizador de dependencias de Bernstein).
 * <p>
 * Evalua parejas ordenadas de tareas comprobando las tres condiciones de
 * Bernstein, identifica conflictos RAW, WAR y WAW, genera la matriz de
 * compatibilidad y construye la representacion textual del grafo de dependencias.
 */
public class AnalizadorBernstein {

    /**
     * Evalua las tres condiciones de Bernstein sobre un par ordenado {@code (pi, pj)}.
     *
     * @param pi tarea precedente segun el orden de referencia
     * @param pj tarea posterior segun el orden de referencia
     * @return diagnostico completo del par
     */
    public DiagnosticoPareja analizarPareja(TareaBernstein pi, TareaBernstein pj) {
        Set<String> rawVars = interseccion(pi.getVariablesEscritura(), pj.getVariablesLectura());
        Set<String> warVars = interseccion(pi.getVariablesLectura(), pj.getVariablesEscritura());
        Set<String> wawVars = interseccion(pi.getVariablesEscritura(), pj.getVariablesEscritura());

        List<ConflictoBernstein> conflictos = new ArrayList<>();
        if (!rawVars.isEmpty()) {
            conflictos.add(new ConflictoBernstein(pi.getId(), pj.getId(), TipoConflicto.RAW, rawVars));
        }
        if (!warVars.isEmpty()) {
            conflictos.add(new ConflictoBernstein(pi.getId(), pj.getId(), TipoConflicto.WAR, warVars));
        }
        if (!wawVars.isEmpty()) {
            conflictos.add(new ConflictoBernstein(pi.getId(), pj.getId(), TipoConflicto.WAW, wawVars));
        }

        return new DiagnosticoPareja(
                pi.getId(),
                pj.getId(),
                rawVars.isEmpty(),
                warVars.isEmpty(),
                wawVars.isEmpty(),
                conflictos
        );
    }

    /* Analiza un conjunto completo de tareas respetando su orden de referencia.*/
    public InformeBernstein analizarConjunto(List<TareaBernstein> tareas) {
        if (tareas == null || tareas.size() < 2) {
            throw new IllegalArgumentException("Se necesitan al menos 2 tareas para analizar dependencias.");
        }

        List<DiagnosticoPareja> diagnosticos = new ArrayList<>();
        List<ConflictoBernstein> aristas = new ArrayList<>();

        int n = tareas.size();
        String[][] matriz = new String[n][n];
        for (int i = 0; i < n; i++) {
            matriz[i][i] = "---";
        }

        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                DiagnosticoPareja diag = analizarPareja(tareas.get(i), tareas.get(j));
                diagnosticos.add(diag);
                if (diag.esCompatible()) {
                    matriz[i][j] = "SI";
                    matriz[j][i] = "SI";
                } else {
                    String etiqueta = String.join(",",
                            diag.conflictos().stream().map(c -> c.tipo().name()).toList());
                    matriz[i][j] = "NO(" + etiqueta + ")";
                    matriz[j][i] = "NO(" + etiqueta + ")";
                    aristas.addAll(diag.conflictos());
                }
            }
        }

        return new InformeBernstein(
                Collections.unmodifiableList(new ArrayList<>(tareas)),
                Collections.unmodifiableList(diagnosticos),
                matriz,
                Collections.unmodifiableList(aristas)
        );
    }

    /*  Devuelve un conjunto predefinido de 4 tareas representativo para pruebas rapidas.*/
    public List<TareaBernstein> obtenerEjemploCuatroTareas() {
        return List.of(
                new TareaBernstein("T1", Set.of("a", "b"), Set.of("x")),
                new TareaBernstein("T2", Set.of("x", "c"), Set.of("y")),
                new TareaBernstein("T3", Set.of("d"), Set.of("a")),
                new TareaBernstein("T4", Set.of("e"), Set.of("z", "y"))
        );
    }

    private Set<String> interseccion(Set<String> a, Set<String> b) {
        Set<String> res = new LinkedHashSet<>();
        for (String elem : a) {
            if (b.contains(elem)) {
                res.add(elem);
            }
        }
        return Collections.unmodifiableSet(res);
    }

    /*Diagnostico detallado para una pareja ordenada de tareas.*/
    public record DiagnosticoPareja(
            String idOrigen,
            String idDestino,
            boolean cumpleRaw,
            boolean cumpleWar,
            boolean cumpleWaw,
            List<ConflictoBernstein> conflictos
    ) {
        public boolean esCompatible() {
            return cumpleRaw && cumpleWar && cumpleWaw;
        }
    }

    /* Resultado global del analisis de Bernstein sobre un conjunto de tareas.*/
    public record InformeBernstein(
            List<TareaBernstein> tareas,
            List<DiagnosticoPareja> diagnosticos,
            String[][] matrizCompatibilidad,
            List<ConflictoBernstein> aristasGrafo
    ) {
    }
}
