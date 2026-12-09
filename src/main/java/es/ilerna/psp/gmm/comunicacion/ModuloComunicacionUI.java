package es.ilerna.psp.gmm.comunicacion;

import es.ilerna.psp.gmm.procesos.ResultadoProceso;
import es.ilerna.psp.gmm.ui.ConsolaHelper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/*Interfaz de consola para el Modulo 04 (Gestion de entrada, salida y registros).*/
public class ModuloComunicacionUI {

    private final ConsolaHelper consola;
    private final GestorFlujos gestorFlujos;

    public ModuloComunicacionUI(ConsolaHelper consola, GestorFlujos gestorFlujos) {
        this.consola = consola;
        this.gestorFlujos = gestorFlujos;
    }

    /*Muestra el submenu del Modulo 04 y ejecuta las demostraciones solicitadas.*/
    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            consola.mostrarCabecera("MODULO 04 | GESTION DE ENTRADA, SALIDA Y REGISTROS");
            System.out.println("[1] M4.1 Captura de salida estandar (getInputStream + BufferedReader)");
            System.out.println("[2] M4.2 Captura de errores (getErrorStream con error controlado)");
            System.out.println("[3] M4.3 Combinacion de flujos (redirectErrorStream(true))");
            System.out.println("[4] M4.4 Registro en ficheros (sobrescribir, anadir y errores)");
            System.out.println("[5] M4.5 Comunicacion padre-hijo con EcoLector (automatica)");
            System.out.println("[6] M4.5 Comunicacion padre-hijo con EcoLector (interactiva)");
            System.out.println("[7] M4.6 Herencia de consola (inheritIO)");
            System.out.println("[8] Ejecutar todas las demostraciones en secuencia");
            System.out.println("[0] Volver al menu principal");

            int opcion = consola.leerEnteroEnRango("\nSeleccione una opcion: ", 0, 8);
            switch (opcion) {
                case 1 -> { ejecutarM41(); consola.pausar(); }
                case 2 -> { ejecutarM42(); consola.pausar(); }
                case 3 -> { ejecutarM43(); consola.pausar(); }
                case 4 -> { ejecutarM44(); consola.pausar(); }
                case 5 -> { ejecutarM45Automatico(); consola.pausar(); }
                case 6 -> { ejecutarM45Interactivo(); consola.pausar(); }
                case 7 -> { ejecutarM46(); consola.pausar(); }
                case 8 -> {
                    ejecutarM41();
                    ejecutarM42();
                    ejecutarM43();
                    ejecutarM44();
                    ejecutarM45Automatico();
                    ejecutarM46();
                    consola.pausar();
                }
                case 0 -> volver = true;
            }
        }
    }

    private void ejecutarM41() {
        consola.mostrarSubtitulo("M4.1 Captura de salida estandar");
        String salida = gestorFlujos.demostrarCapturaStdout();
        System.out.println(salida);
    }

    private void ejecutarM42() {
        consola.mostrarSubtitulo("M4.2 Captura de errores separados");
        ResultadoProceso res = gestorFlujos.demostrarCapturaErrores();
        System.out.println("Codigo de salida: " + res.getCodigoSalidaTexto());
        System.out.println("-- STDOUT capturado --");
        System.out.print(res.salidaEstandar());
        System.out.println("-- STDERR capturado --");
        System.out.print(res.salidaError());
    }

    private void ejecutarM43() {
        consola.mostrarSubtitulo("M4.3 Combinacion de flujos con redirectErrorStream(true)");
        ResultadoProceso res = gestorFlujos.demostrarCombinacionFlujos();
        System.out.println("-- Flujo combinado (stdout + stderr por getInputStream) --");
        System.out.print(res.salidaEstandar());
        System.out.println("\nExplicacion tecnica:");
        System.out.println("- Con redirectErrorStream(true), el sistema operativo redirige stderr al mismo");
        System.out.println("  pipe que stdout, conservando el orden cronologico aproximado de emision y");
        System.out.println("  permitiendo leer ambos con un unico BufferedReader sin riesgo de bloqueo.");
        System.out.println("- Con flujos separados (redirectErrorStream(false)), es necesario leer");
        System.out.println("  getInputStream() y getErrorStream() concurrentemente (dos hilos) para evitar");
        System.out.println("  interbloqueos si el buffer de uno de ellos se llena, pero se distingue el origen.");
    }

    private void ejecutarM44() {
        consola.mostrarSubtitulo("M4.4 Registro persistente en ficheros (UTF-8)");
        try {
            GestorFlujos.ResumenFicherosM4 resumen = gestorFlujos.demostrarRegistroEnFicheros(Path.of("logs"));
            System.out.println("Fichero de salida : " + resumen.ficheroSalida().toAbsolutePath());
            System.out.println("--- Contenido de m4_salida.txt ---");
            System.out.print(resumen.contenidoSalida());
            System.out.println("\nFichero de errores: " + resumen.ficheroErrores().toAbsolutePath());
            System.out.println("--- Contenido de m4_errores.txt ---");
            System.out.print(resumen.contenidoErrores());
        } catch (IOException e) {
            System.out.println("Error al gestionar ficheros de registro: " + e.getMessage());
        }
    }

    private void ejecutarM45Automatico() {
        consola.mostrarSubtitulo("M4.5 Comunicacion padre-hijo con EcoLector (prueba automatica)");
        try {
            List<String> mensajes = List.of(
                    "Hola EcoLector desde GMM-Java",
                    "Prueba de comunicacion bidireccional UTF-8",
                    "Tercer mensaje de verificacion"
            );
            List<String> respuestas = gestorFlujos.comunicarConEcoLector(mensajes, true);
            for (String linea : respuestas) {
                System.out.println("  [Hijo -> Padre] " + linea);
            }
        } catch (IOException e) {
            System.out.println("Error en comunicacion con EcoLector: " + e.getMessage());
        }
    }

    private void ejecutarM45Interactivo() {
        consola.mostrarSubtitulo("M4.5 Comunicacion interactiva con EcoLector");
        System.out.println("Escriba mensajes para enviar al subproceso EcoLector.");
        System.out.println("Introduzca 'FIN' para finalizar y obtener todas las respuestas.");
        List<String> mensajes = new ArrayList<>();
        while (true) {
            String linea = consola.leerTextoOpcional("Mensaje > ");
            if ("FIN".equalsIgnoreCase(linea) || "SALIR".equalsIgnoreCase(linea)) {
                break;
            }
            if (!linea.isEmpty()) {
                mensajes.add(linea);
            }
        }
        try {
            List<String> respuestas = gestorFlujos.comunicarConEcoLector(mensajes, true);
            System.out.println("\nRespuestas recibidas del proceso hijo:");
            for (String r : respuestas) {
                System.out.println("  " + r);
            }
        } catch (IOException e) {
            System.out.println("Error en comunicacion con EcoLector: " + e.getMessage());
        }
    }

    private void ejecutarM46() {
        consola.mostrarSubtitulo("M4.6 Herencia de consola mediante inheritIO()");
        System.out.println("Nota: inheritIO() se prueba de forma independiente porque es incompatible con");
        System.out.println("      la captura mediante getInputStream()/getOutputStream()/redirectOutput().");
        System.out.println("Salida directa del subproceso en esta consola:");
        ResultadoProceso res = gestorFlujos.demostrarHerenciaConsola();
        System.out.println("Estado final tras inheritIO(): " + res.estado().getEtiqueta()
                + " (codigo=" + res.getCodigoSalidaTexto() + ")");
    }
}
