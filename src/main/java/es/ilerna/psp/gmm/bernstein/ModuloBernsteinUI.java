package es.ilerna.psp.gmm.bernstein;

import es.ilerna.psp.gmm.ui.ConsolaHelper;
import es.ilerna.psp.gmm.util.GestorLogs;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/*Interfaz de consola para el Modulo 06 (Analizador de dependencias de Bernstein).*/
public class ModuloBernsteinUI {

    private final ConsolaHelper consola;
    private final AnalizadorBernstein analizador;
    private final GestorLogs gestorLogs;

    public ModuloBernsteinUI(ConsolaHelper consola, GestorLogs gestorLogs) {
        this.consola = consola;
        this.analizador = new AnalizadorBernstein();
        this.gestorLogs = gestorLogs;
    }

    /*Ejecuta el menu del Modulo 06 permitiendo cargar ejemplos o introducir tareas.*/
    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            consola.mostrarCabecera("MODULO 06 | ANALIZADOR DE DEPENDENCIAS DE BERNSTEIN");
            System.out.println("[1] Analizar conjunto de ejemplo (4 tareas: T1..T4)");
            System.out.println("[2] Introducir conjunto personalizado de tareas (minimo 4 recomendado)");
            System.out.println("[0] Volver al menu principal");

            int opcion = consola.leerEnteroEnRango("\nSeleccione una opcion: ", 0, 2);
            switch (opcion) {
                case 1 -> {
                    List<TareaBernstein> tareas = analizador.obtenerEjemploCuatroTareas();
                    AnalizadorBernstein.InformeBernstein informe = analizador.analizarConjunto(tareas);
                    mostrarInforme(informe);
                    gestorLogs.registrar("MODULO_06", "Analisis Bernstein ejecutado sobre ejemplo de 4 tareas.");
                    consola.pausar();
                }
                case 2 -> {
                    List<TareaBernstein> tareas = solicitarTareasUsuario();
                    AnalizadorBernstein.InformeBernstein informe = analizador.analizarConjunto(tareas);
                    mostrarInforme(informe);
                    gestorLogs.registrar("MODULO_06", "Analisis Bernstein ejecutado sobre " + tareas.size() + " tareas.");
                    consola.pausar();
                }
                case 0 -> volver = true;
            }
        }
    }

    private List<TareaBernstein> solicitarTareasUsuario() {
        int cantidad = consola.leerEnteroEnRango("Numero de tareas a definir (entre 4 y 10): ", 4, 10);
        List<TareaBernstein> tareas = new ArrayList<>();
        Set<String> idsUsados = new LinkedHashSet<>();

        for (int i = 1; i <= cantidad; i++) {
            System.out.println("\n--- Definicion de la tarea " + i + " ---");
            String id;
            while (true) {
                id = consola.leerTextoNoVacio("Identificador (ej. T" + i + "): ");
                if (idsUsados.add(id)) {
                    break;
                }
                System.out.println("El identificador '" + id + "' ya existe. Use otro distinto.");
            }
            Set<String> lectura = parsearVariables(
                    consola.leerTextoOpcional("Variables leidas L(" + id + ") separadas por comas (ej. a,b): "));
            Set<String> escritura = parsearVariables(
                    consola.leerTextoOpcional("Variables escritas E(" + id + ") separadas por comas (ej. x,y): "));
            tareas.add(new TareaBernstein(id, lectura, escritura));
        }
        return tareas;
    }

    private Set<String> parsearVariables(String entrada) {
        Set<String> conjunto = new LinkedHashSet<>();
        if (entrada == null || entrada.isBlank()) {
            return conjunto;
        }
        for (String token : entrada.split("[,;\\s]+")) {
            String limpio = token.trim();
            if (!limpio.isEmpty()) {
                conjunto.add(limpio);
            }
        }
        return conjunto;
    }

    /*Imprime el informe completo: definiciones, diagnosticos, matriz y grafo textual. */
    public static void mostrarInforme(AnalizadorBernstein.InformeBernstein informe) {
        System.out.println("\n--- M6.1 Tareas definidas ---");
        for (TareaBernstein t : informe.tareas()) {
            System.out.println("  " + t);
        }

        System.out.println("\n--- M6.2 / M6.3 Analisis por parejas y justificacion ---");
        for (AnalizadorBernstein.DiagnosticoPareja d : informe.diagnosticos()) {
            System.out.printf("%nPareja (%s, %s): %s%n",
                    d.idOrigen(), d.idDestino(),
                    d.esCompatible() ? "COMPATIBLES en paralelo" : "INCOMPATIBLES (dependencia detectada)");
            System.out.println("  1) E(" + d.idOrigen() + ") n L(" + d.idDestino() + ") = vacio -> "
                    + (d.cumpleRaw() ? "CUMPLE" : "INCUMPLE [RAW]"));
            System.out.println("  2) L(" + d.idOrigen() + ") n E(" + d.idDestino() + ") = vacio -> "
                    + (d.cumpleWar() ? "CUMPLE" : "INCUMPLE [WAR]"));
            System.out.println("  3) E(" + d.idOrigen() + ") n E(" + d.idDestino() + ") = vacio -> "
                    + (d.cumpleWaw() ? "CUMPLE" : "INCUMPLE [WAW]"));
            for (ConflictoBernstein c : d.conflictos()) {
                System.out.println("     -> Conflicto " + c.tipo().getDescripcion()
                        + " en variables: " + c.variablesEnConflicto());
            }
        }

        System.out.println("\n--- M6.4 Matriz de compatibilidad ---");
        List<TareaBernstein> tareas = informe.tareas();
        System.out.printf("%-12s", "");
        for (TareaBernstein t : tareas) {
            System.out.printf("%-16s", t.getId());
        }
        System.out.println();
        String[][] m = informe.matrizCompatibilidad();
        for (int i = 0; i < tareas.size(); i++) {
            System.out.printf("%-12s", tareas.get(i).getId());
            for (int j = 0; j < tareas.size(); j++) {
                System.out.printf("%-16s", m[i][j]);
            }
            System.out.println();
        }

        System.out.println("\n--- M6.5 Grafo de dependencias (lista de aristas y esquema textual) ---");
        if (informe.aristasGrafo().isEmpty()) {
            System.out.println("  Sin aristas de dependencia. Todas las tareas pueden ejecutarse en paralelo.");
        } else {
            for (ConflictoBernstein c : informe.aristasGrafo()) {
                System.out.printf("  %s ---> %s  [%s | variables: %s]%n",
                        c.idOrigen(), c.idDestino(), c.tipo().name(), c.variablesEnConflicto());
            }
        }

        System.out.println("\nNota metodologica:");
        System.out.println("El analisis de Bernstein es un modelo estatico basado en conjuntos declarados de");
        System.out.println("lectura/escritura. No garantiza por si solo la ausencia de problemas reales de");
        System.out.println("concurrencia (aliasing de referencias, E/S compartida, operaciones no atomicas");
        System.out.println("o condiciones de carrera dinamicas).");
    }
}
