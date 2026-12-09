package es.ilerna.psp.gmm.planificacion;

import es.ilerna.psp.gmm.ui.ConsolaHelper;
import es.ilerna.psp.gmm.util.GestorLogs;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/*Interfaz de consola para el Modulo 07 (Simulador de algoritmos de planificacion de CPU).*/
public class ModuloPlanificacionUI {

    private final ConsolaHelper consola;
    private final SimuladorCPU simulador;
    private final BancoPruebasPlanificacion bancoPruebas;
    private final GestorLogs gestorLogs;

    public ModuloPlanificacionUI(ConsolaHelper consola, GestorLogs gestorLogs) {
        this.consola = consola;
        this.simulador = new SimuladorCPU();
        this.bancoPruebas = new BancoPruebasPlanificacion(simulador);
        this.gestorLogs = gestorLogs;
    }

    /*Ejecuta el menu del Modulo 07.*/
    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            consola.mostrarCabecera("MODULO 07 | SIMULADOR DE PLANIFICACION DE CPU");
            System.out.println("[1] Ejecutar un caso del banco de pruebas (Pruebas 01..10)");
            System.out.println("[2] Ejecutar todos los casos del banco de pruebas y guardar evidencias");
            System.out.println("[3] Simular algoritmo sobre procesos introducidos manualmente");
            System.out.println("[4] Comparar los 6 algoritmos sobre el mismo conjunto de procesos");
            System.out.println("[0] Volver al menu principal");

            int opcion = consola.leerEnteroEnRango("\nSeleccione una opcion: ", 0, 4);
            switch (opcion) {
                case 1 -> { ejecutarCasoIndividual(); consola.pausar(); }
                case 2 -> { ejecutarTodosLosCasos(); consola.pausar(); }
                case 3 -> { simularManual(); consola.pausar(); }
                case 4 -> { compararAlgoritmos(); consola.pausar(); }
                case 0 -> volver = true;
            }
        }
    }

    private void ejecutarCasoIndividual() {
        List<BancoPruebasPlanificacion.CasoPrueba> casos = bancoPruebas.obtenerCasos();
        consola.mostrarSubtitulo("BANCO DE PRUEBAS DISPONIBLE");
        for (int i = 0; i < casos.size(); i++) {
            BancoPruebasPlanificacion.CasoPrueba c = casos.get(i);
            System.out.printf("[%2d] Prueba %s - %s (%s)%n", i + 1, c.codigo(), c.titulo(), c.objetivo());
        }
        int sel = consola.leerEnteroEnRango("\nSeleccione numero de prueba: ", 1, casos.size());
        BancoPruebasPlanificacion.CasoPrueba caso = casos.get(sel - 1);
        System.out.println();
        System.out.print(bancoPruebas.ejecutarCasoComoTexto(caso));
        gestorLogs.registrar("MODULO_07", "Ejecutada Prueba " + caso.codigo() + " (" + caso.titulo() + ").");
    }

    private void ejecutarTodosLosCasos() {
        consola.mostrarSubtitulo("EJECUCION COMPLETA DEL BANCO DE PRUEBAS (01..10)");
        for (BancoPruebasPlanificacion.CasoPrueba caso : bancoPruebas.obtenerCasos()) {
            System.out.print(bancoPruebas.ejecutarCasoComoTexto(caso));
            System.out.println();
        }
        try {
            bancoPruebas.exportarTodo(Path.of("datos", "planificacion"), Path.of("evidencias"));
            System.out.println("Evidencias exportadas correctamente en 'evidencias/' y 'datos/planificacion/'.");
            gestorLogs.registrar("MODULO_07", "Ejecutado y exportado banco completo de 10 pruebas.");
        } catch (IOException e) {
            System.out.println("Aviso al exportar evidencias: " + e.getMessage());
        }
    }

    private void simularManual() {
        List<ProcesoPlanificacion> procesos = solicitarProcesos();
        AlgoritmoPlanificacion algoritmo = seleccionarAlgoritmo();
        Integer quantum = null;
        if (algoritmo == AlgoritmoPlanificacion.ROUND_ROBIN) {
            quantum = consola.leerEnteroMinimo("Introduzca quantum (> 0): ", 1);
        }
        ResultadoPlanificacion resultado = simulador.simular(procesos, algoritmo, quantum);
        System.out.println();
        System.out.print(resultado.formatearInforme());
        gestorLogs.registrar("MODULO_07", "Simulacion manual ejecutada con " + resultado.getTituloAlgoritmo());
    }

    private void compararAlgoritmos() {
        consola.mostrarSubtitulo("M7.5 COMPARADOR DE ALGORITMOS");
        System.out.println("[1] Usar dataset de ejemplo (Prueba 04 con prioridades)");
        System.out.println("[2] Usar dataset propio de llegadas simultaneas (Prueba 10)");
        System.out.println("[3] Introducir procesos manualmente");
        int fuente = consola.leerEnteroEnRango("Seleccione fuente de procesos: ", 1, 3);

        List<ProcesoPlanificacion> procesos = switch (fuente) {
            case 1 -> bancoPruebas.obtenerCasos().get(3).procesos();
            case 2 -> bancoPruebas.obtenerCasos().get(9).procesos();
            default -> solicitarProcesos();
        };

        int quantum = consola.leerEnteroMinimo("Quantum para Round Robin (> 0): ", 1);
        List<ResultadoPlanificacion> resultados = simulador.compararTodos(procesos, quantum);

        imprimirTablaComparativa(resultados);
        gestorLogs.registrar("MODULO_07", "Comparativa de los 6 algoritmos ejecutada (q=" + quantum + ").");
    }

    /* Imprime la tabla comparativa del apartado M7.5 y la discusion de ventajas e inconvenientes.*/
    public static void imprimirTablaComparativa(List<ResultadoPlanificacion> resultados) {
        System.out.println("\nTABLA COMPARATIVA DE ALGORITMOS (M7.5)");
        System.out.println("-------------------------------------------------------------------------------------------");
        System.out.printf("%-34s %-12s %-12s %-14s %-10s%n",
                "Algoritmo", "Espera Med.", "Retorno Med.", "1a Resp. Med.", "Cambios");
        System.out.println("-------------------------------------------------------------------------------------------");
        for (ResultadoPlanificacion r : resultados) {
            System.out.printf("%-34s %-12.2f %-12.2f %-14.2f %-10d%n",
                    r.getTituloAlgoritmo(),
                    r.tiempoEsperaMedio(),
                    r.tiempoRetornoMedio(),
                    r.tiempoRespuestaMedio(),
                    r.cambiosProceso());
        }
        System.out.println("-------------------------------------------------------------------------------------------");
        System.out.println("\nAnalisis comparativo:");
        System.out.println("- FCFS es simple y sin inanicion, pero sufre el efecto convoy ante rafagas largas.");
        System.out.println("- SJF y SRTF reducen la espera media, pero pueden provocar inanicion en procesos largos");
        System.out.println("  y requieren conocer o estimar la duracion de la rafaga de antemano.");
        System.out.println("- Round Robin mejora la primera respuesta y reparte la CPU de forma equitativa,");
        System.out.println("  a costa de aumentar los cambios de contexto si el quantum es demasiado pequeno.");
        System.out.println("- Prioridades atiende antes tareas criticas, pero sin envejecimiento puede causar inanicion.");
        System.out.println("Ningun algoritmo es optimo para todos los escenarios: la eleccion depende del objetivo.");
    }

    private AlgoritmoPlanificacion seleccionarAlgoritmo() {
        AlgoritmoPlanificacion[] valores = AlgoritmoPlanificacion.values();
        System.out.println("\nSeleccione algoritmo:");
        for (int i = 0; i < valores.length; i++) {
            System.out.printf("[%d] %s%n", i + 1, valores[i].getNombre());
        }
        int sel = consola.leerEnteroEnRango("Opcion: ", 1, valores.length);
        return valores[sel - 1];
    }

    private List<ProcesoPlanificacion> solicitarProcesos() {
        int n = consola.leerEnteroEnRango("Numero de procesos (1..15): ", 1, 15);
        List<ProcesoPlanificacion> lista = new ArrayList<>();
        Set<String> ids = new HashSet<>();

        for (int i = 1; i <= n; i++) {
            System.out.println("\n--- Proceso " + i + " ---");
            String id;
            while (true) {
                id = consola.leerTextoNoVacio("ID (ej. P" + i + "): ");
                if (ids.add(id)) {
                    break;
                }
                System.out.println("El ID '" + id + "' ya esta en uso.");
            }
            int llegada = consola.leerEnteroMinimo("Tiempo de llegada (>= 0): ", 0);
            int rafaga = consola.leerEnteroMinimo("Rafaga de CPU (> 0): ", 1);
            int prioridad = consola.leerEnteroMinimo("Prioridad (>= 1, siendo 1 la mas alta): ", 1);
            lista.add(new ProcesoPlanificacion(id, llegada, rafaga, prioridad));
        }
        return lista;
    }
}
