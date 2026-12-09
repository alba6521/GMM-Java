package es.ilerna.psp.gmm.ui;

import java.util.Scanner;

/**Utilidades de entrada y formato para la interfaz de consola de GMM-Java.
 * Centraliza la lectura segura de opciones, cadenas y pausas para evitar
 * duplicacion de codigo entre los modulos.
 */
public class ConsolaHelper {

    public static final String LINEA_DOBLE = "====================================================";
    public static final String LINEA_SIMPLE = "----------------------------------------------------";

    private final Scanner scanner;

    /*Construye el asistente de consola reutilizando un unico {@link Scanner}.*/
    public ConsolaHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    /*Imprime una cabecera destacada para un modulo o seccion.*/
    public void mostrarCabecera(String titulo) {
        System.out.println();
        System.out.println(LINEA_DOBLE);
        System.out.println("  " + titulo);
        System.out.println(LINEA_DOBLE);
    }

    /*Imprime un subtitulo delimitado por una linea simple.*/
    public void mostrarSubtitulo(String subtitulo) {
        System.out.println();
        System.out.println(LINEA_SIMPLE);
        System.out.println("  " + subtitulo);
        System.out.println(LINEA_SIMPLE);
    }

    /*Solicita un numero entero dentro del rango {@code [min, max]} repitiendo la peticion hasta obtener una entrada valida.*/
    public int leerEnteroEnRango(String mensaje, int min, int max) {
        while (true) {
            System.out.print(mensaje);
            String linea = leerLineaCruda();
            try {
                int valor = Integer.parseInt(linea.trim());
                if (valor >= min && valor <= max) {
                    return valor;
                }
                System.out.printf("Entrada fuera de rango. Introduzca un valor entre %d y %d.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("Entrada no valida. Debe introducir un numero entero.");
            }
        }
    }

    /*Solicita un numero entero mayor o igual que un minimo dado.*/
    public int leerEnteroMinimo(String mensaje, int min) {
        while (true) {
            System.out.print(mensaje);
            String linea = leerLineaCruda();
            try {
                int valor = Integer.parseInt(linea.trim());
                if (valor >= min) {
                    return valor;
                }
                System.out.printf("El valor debe ser mayor o igual que %d.%n", min);
            } catch (NumberFormatException e) {
                System.out.println("Entrada no valida. Debe introducir un numero entero.");
            }
        }
    }

    /*Lee una cadena no vacia desde consola.*/
    public String leerTextoNoVacio(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String linea = leerLineaCruda().trim();
            if (!linea.isEmpty()) {
                return linea;
            }
            System.out.println("El valor no puede estar vacio.");
        }
    }

    /*Lee una cadena opcional (puede ser vacia para aceptar valor por defecto).*/
    public String leerTextoOpcional(String mensaje) {
        System.out.print(mensaje);
        return leerLineaCruda().trim();
    }

    /*Lee una linea cruda controlando el fin de flujo de entrada.*/
    public String leerLineaCruda() {
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine();
    }

    /*Pausa la ejecucion esperando a que el usuario pulse Enter.*/
    public void pausar() {
        System.out.print("\nPulse ENTER para continuar...");
        leerLineaCruda();
    }
}
