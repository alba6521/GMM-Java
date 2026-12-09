package es.ilerna.psp.gmm.worker;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Programa Java auxiliar lanzado como subproceso independiente desde los modulos
 * 02, 03 y 04 de GMM-Java.
 * <p>
 * Modos soportados:
 * <ul>
 *   <li>{@code --ok [args...]}: muestra argumentos y directorio actual y termina con codigo 0.</li>
 *   <li>{@code --exit <codigo>}: imprime un mensaje y finaliza mediante {@code System.exit(codigo)}.</li>
 *   <li>{@code --sleep <ms>}: simula una tarea larga durmiendo los milisegundos indicados.</li>
 *   <li>{@code --error-controlado}: escribe en salida estandar y salida de error y termina con codigo 3.</li>
 *   <li>{@code --flujos-mixtos}: emite mensajes alternos en stdout y stderr para demostrar redireccion.</li>
 * </ul>
 */
public class ClaseAuxiliarDemo {

    public static void main(String[] args) {
        String modo = args.length > 0 ? args[0] : "--ok";
        String dirTrabajo = Path.of("").toAbsolutePath().normalize().toString();

        switch (modo) {
            case "--exit" -> {
                int codigo = 1;
                if (args.length > 1) {
                    try {
                        codigo = Integer.parseInt(args[1]);
                    } catch (NumberFormatException e) {
                        System.err.println("Codigo de salida no valido: " + args[1]);
                        System.exit(2);
                    }
                }
                System.out.println("[ClaseAuxiliarDemo] Finalizando intencionadamente con System.exit(" + codigo + ")");
                System.exit(codigo);
            }
            case "--sleep" -> {
                long ms = 5000L;
                if (args.length > 1) {
                    try {
                        ms = Math.max(0L, Long.parseLong(args[1]));
                    } catch (NumberFormatException ignored) {
                        ms = 5000L;
                    }
                }
                System.out.println("[ClaseAuxiliarDemo] Iniciando espera simulada de " + ms + " ms...");
                System.out.flush();
                try {
                    Thread.sleep(ms);
                    System.out.println("[ClaseAuxiliarDemo] Espera completada sin interrupciones.");
                } catch (InterruptedException e) {
                    System.err.println("[ClaseAuxiliarDemo] Proceso interrumpido durante la espera.");
                    Thread.currentThread().interrupt();
                    System.exit(130);
                }
            }
            case "--error-controlado" -> {
                System.out.println("[STDOUT] Proceso auxiliar iniciado en: " + dirTrabajo);
                System.err.println("[STDERR] Error controlado generado por ClaseAuxiliarDemo (codigo 3).");
                System.err.println("[STDERR] Detalle tecnico: validacion simulada fallida.");
                System.exit(3);
            }
            case "--flujos-mixtos" -> {
                System.out.println("[STDOUT] Linea 1: inicio de procesamiento.");
                System.err.println("[STDERR] Aviso 1: mensaje emitido por flujo de error.");
                System.out.println("[STDOUT] Linea 2: operacion intermedia completada.");
                System.err.println("[STDERR] Aviso 2: segundo mensaje en stderr.");
                System.out.println("[STDOUT] Linea 3: fin de procesamiento sin fallo.");
            }
            default -> {
                byte[] dummy = dirTrabajo.getBytes(StandardCharsets.UTF_8);
                System.out.println("[ClaseAuxiliarDemo] Ejecucion correcta.");
                System.out.println("Directorio de trabajo del subproceso: " + new String(dummy, StandardCharsets.UTF_8));
                System.out.println("Argumentos recibidos (" + args.length + "): " + Arrays.toString(args));
                System.out.println("PID del subproceso: " + ProcessHandle.current().pid());
            }
        }
    }
}
