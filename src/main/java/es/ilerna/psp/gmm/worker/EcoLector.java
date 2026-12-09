package es.ilerna.psp.gmm.worker;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Programa auxiliar del Modulo 04 (M4.5 - Comunicacion padre-hijo).
 * <p>
 * Lee mensajes linea a linea desde su entrada estandar en UTF-8 y responde por
 * su salida estandar con un resumen procesado. Finaliza limpiamente al recibir
 * {@code FIN} o {@code SALIR}, o cuando el proceso padre cierra su flujo de entrada.
 */
public class EcoLector {

    public static void main(String[] args) {
        int contadorLineas = 0;

        try (BufferedReader lector = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
             PrintWriter escritor = new PrintWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8), true)) {

            escritor.println("ECOLECTOR LISTO (PID=" + ProcessHandle.current().pid() + "). Envie lineas o 'FIN' para terminar.");
            String linea;
            while ((linea = lector.readLine()) != null) {
                String limpia = linea.trim();
                if ("FIN".equalsIgnoreCase(limpia) || "SALIR".equalsIgnoreCase(limpia)) {
                    escritor.println("ECOLECTOR: Instruccion de cierre recibida. Total mensajes procesados: " + contadorLineas);
                    break;
                }
                contadorLineas++;
                String respuesta = String.format(
                        "ECO #%d -> longitud=%d | mayusculas=\"%s\"",
                        contadorLineas,
                        linea.length(),
                        linea.toUpperCase(Locale.ROOT)
                );
                escritor.println(respuesta);
            }
        } catch (IOException e) {
            System.err.println("Error en EcoLector: " + e.getMessage());
            System.exit(1);
        }
    }
}
