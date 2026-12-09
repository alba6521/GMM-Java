package es.ilerna.psp.gmm.ui;

import es.ilerna.psp.gmm.bernstein.ModuloBernsteinUI;
import es.ilerna.psp.gmm.comunicacion.GestorFlujos;
import es.ilerna.psp.gmm.comunicacion.ModuloComunicacionUI;
import es.ilerna.psp.gmm.entorno.ModuloEntornoUI;
import es.ilerna.psp.gmm.planificacion.ModuloPlanificacionUI;
import es.ilerna.psp.gmm.procesos.EjecutorProcesos;
import es.ilerna.psp.gmm.procesos.ModuloProcesosUI;
import es.ilerna.psp.gmm.util.GestorLogs;
import es.ilerna.psp.gmm.util.SistemaOperativo;
import es.ilerna.psp.gmm.worker.Lanzador;
import es.ilerna.psp.gmm.worker.ModuloParaleloUI;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * Menu principal de GMM-Java. Coordina la navegacion entre los siete modulos
 * funcionales y la consulta de registros de ejecucion, aislando fallos para que
 * un error puntual no cierre la aplicacion.
 */
public class MenuPrincipal {

    private final ConsolaHelper consola;
    private final GestorLogs gestorLogs;
    private final EjecutorProcesos ejecutorProcesos;

    private final ModuloEntornoUI moduloEntorno;
    private final ModuloProcesosUI moduloProcesos;
    private final ModuloComunicacionUI moduloComunicacion;
    private final ModuloParaleloUI moduloParalelo;
    private final ModuloBernsteinUI moduloBernstein;
    private final ModuloPlanificacionUI moduloPlanificacion;

    /* Inicializa todos los componentes y modulos de la aplicacion.*/
    public MenuPrincipal() {
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        this.consola = new ConsolaHelper(scanner);
        this.gestorLogs = new GestorLogs();
        this.ejecutorProcesos = new EjecutorProcesos(gestorLogs);

        this.moduloEntorno = new ModuloEntornoUI(consola, gestorLogs);
        this.moduloProcesos = new ModuloProcesosUI(consola, ejecutorProcesos);
        this.moduloComunicacion = new ModuloComunicacionUI(consola, new GestorFlujos(ejecutorProcesos, gestorLogs));
        this.moduloParalelo = new ModuloParaleloUI(consola, new Lanzador(ejecutorProcesos, gestorLogs));
        this.moduloBernstein = new ModuloBernsteinUI(consola, gestorLogs);
        this.moduloPlanificacion = new ModuloPlanificacionUI(consola, gestorLogs);
    }

    /*Bucle principal del menu interactivo de consola.*/
    public void iniciar() {
        gestorLogs.registrar("SISTEMA", "Inicio de sesion GMM-Java.");
        boolean salir = false;

        while (!salir) {
            mostrarPantallaPrincipal();
            int opcion = consola.leerEnteroEnRango("\nSeleccione una opcion: ", 0, 8);

            try {
                switch (opcion) {
                    case 1 -> moduloEntorno.ejecutar();
                    case 2 -> moduloProcesos.ejecutarModulo2();
                    case 3 -> moduloProcesos.ejecutarModulo3();
                    case 4 -> moduloComunicacion.ejecutar();
                    case 5 -> moduloParalelo.ejecutar();
                    case 6 -> moduloBernstein.ejecutar();
                    case 7 -> moduloPlanificacion.ejecutar();
                    case 8 -> consultarRegistros();
                    case 0 -> {
                        salir = true;
                        gestorLogs.registrar("SISTEMA", "Cierre ordenado de GMM-Java.");
                        System.out.println("\nCerrando GMM-Java. Hasta pronto.");
                    }
                }
            } catch (Exception e) {
                System.err.println("\n[ERROR CONTROLADO] Se produjo una incidencia inesperada en el modulo: "
                        + e.getMessage());
                gestorLogs.registrar("ERROR", "Excepcion capturada en menu principal: " + e.getClass().getSimpleName()
                        + " - " + e.getMessage());
                consola.pausar();
            }
        }
    }

    private void mostrarPantallaPrincipal() {
        SistemaOperativo os = SistemaOperativo.detectarActual();
        String nombreOs = System.getProperty("os.name", "Desconocido");
        String versionJava = System.getProperty("java.version", "Desconocida");
        int cpus = Runtime.getRuntime().availableProcessors();

        System.out.println();
        System.out.println("====================================================");
        System.out.println("         GMM-JAVA | GESTOR MULTIPROCESO");
        System.out.println("====================================================");
        System.out.println("Sistema operativo: " + os.getEtiqueta() + " (" + nombreOs + ")");
        System.out.println("Version de Java: " + versionJava);
        System.out.println("Procesadores disponibles: " + cpus);
        System.out.println("====================================================");
        System.out.println("[1] Informacion del sistema");
        System.out.println("[2] Ejecutor multiplataforma de comandos");
        System.out.println("[3] Control y supervision de procesos");
        System.out.println("[4] Gestion de entrada/salida y logs");
        System.out.println("[5] Procesamiento paralelo de ficheros");
        System.out.println("[6] Analisis de dependencias de Bernstein");
        System.out.println("[7] Simulador de planificacion de CPU");
        System.out.println("[8] Consultar registros de ejecucion");
        System.out.println("[0] Salir");
    }

    private void consultarRegistros() {
        consola.mostrarCabecera("REGISTROS DE EJECUCION DE GMM-JAVA");
        consola.mostrarSubtitulo("Historial de procesos en la sesion actual");
        ModuloProcesosUI.imprimirTablaHistorial(ejecutorProcesos.getHistorial());

        consola.mostrarSubtitulo("Registro persistente (" + gestorLogs.getFicheroLog() + ")");
        List<String> lineas = gestorLogs.leerLineas();
        if (lineas.isEmpty()) {
            System.out.println("El fichero de log aun no contiene registros.");
        } else {
            int inicio = Math.max(0, lineas.size() - 30);
            if (inicio > 0) {
                System.out.println("... mostrando las ultimas 30 de " + lineas.size() + " lineas ...");
            }
            for (int i = inicio; i < lineas.size(); i++) {
                System.out.println(lineas.get(i));
            }
        }
        consola.pausar();
    }
}
