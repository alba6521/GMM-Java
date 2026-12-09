package es.ilerna.psp.gmm.entorno;

import es.ilerna.psp.gmm.ui.ConsolaHelper;
import es.ilerna.psp.gmm.util.GestorLogs;

import java.util.Map;

/*Interfaz de consola para el Modulo 01 (Monitor de entorno y propiedades del sistema).*/
public class ModuloEntornoUI {

    private final MonitorSistema monitor;
    private final ConsolaHelper consola;
    private final GestorLogs gestorLogs;

    public ModuloEntornoUI(ConsolaHelper consola, GestorLogs gestorLogs) {
        this.monitor = new MonitorSistema();
        this.consola = consola;
        this.gestorLogs = gestorLogs;
    }

    /* Muestra el informe completo del sistema operativo, JVM y variables de entorno.*/
    public void ejecutar() {
        consola.mostrarCabecera("MODULO 01 | MONITOR DE ENTORNO Y PROPIEDADES DEL SISTEMA");
        InformeSistema informe = monitor.recopilarInforme();

        consola.mostrarSubtitulo("M1.1. Identificacion del sistema operativo (System.getProperty)");
        System.out.println("Sistema operativo      : " + informe.osNombre());
        System.out.println("Version / Arquitectura : " + informe.osVersion() + " / " + informe.osArquitectura());
        System.out.println("Version de Java        : " + informe.javaVersion() + " (" + informe.javaVendor() + ")");
        System.out.println("Directorio de trabajo  : " + informe.directorioTrabajo());
        System.out.println("Directorio personal    : " + informe.directorioUsuario());
        System.out.println("Directorio temporal    : " + informe.directorioTemporal());

        consola.mostrarSubtitulo("M1.2. Informacion de la JVM (Runtime.getRuntime)");
        System.out.println("Procesadores disponibles : " + informe.procesadoresDisponibles());
        System.out.println("Memoria total del heap   : " + MonitorSistema.formatearMiB(informe.memoriaTotalHeapBytes()));
        System.out.println("Memoria libre del heap   : " + MonitorSistema.formatearMiB(informe.memoriaLibreHeapBytes()));
        System.out.println("Memoria maxima de la JVM : " + MonitorSistema.formatearMiB(informe.memoriaMaximaHeapBytes()));
        System.out.println("NOTA: Estas cantidades corresponden a la memoria gestionada por el heap de la JVM");
        System.out.println("      y no representan necesariamente la memoria RAM fisica total del equipo.");

        consola.mostrarSubtitulo("M1.3. Variables de entorno relevantes (ProcessBuilder.environment)");
        for (Map.Entry<String, String> entrada : informe.variablesEntorno().entrySet()) {
            System.out.printf("%-12s = %s%n", entrada.getKey(), entrada.getValue());
        }

        consola.mostrarSubtitulo("M1.4. Identificacion multiplataforma");
        System.out.println("Plataforma detectada   : " + informe.tipoSistema().getEtiqueta());
        if (informe.tipoSistema().esSoportado()) {
            System.out.println("Estado de compatibilidad: SOPORTADO para ejecucion de comandos especificos.");
        } else {
            System.out.println("AVISO: Sistema operativo '" + informe.osNombre()
                    + "' no soportado para la ejecucion de comandos especificos de Windows/Linux.");
        }

        gestorLogs.registrar("MODULO_01", "Consulta de entorno completada. SO=" + informe.osNombre()
                + ", JVM=" + informe.javaVersion() + ", CPUs=" + informe.procesadoresDisponibles());
        consola.pausar();
    }
}
