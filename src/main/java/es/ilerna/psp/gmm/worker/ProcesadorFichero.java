package es.ilerna.psp.gmm.worker;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

/**
 * Proceso secundario del Modulo 05 (M5.2).
 * <p>
 * Recibe por argumentos:
 * <ol>
 *   <li>Ruta del fichero de entrada.</li>
 *   <li>Vocal a contar ({@code A}, {@code E}, {@code I}, {@code O} o {@code U}).</li>
 *   <li>Ruta del fichero donde se guardara el resultado.</li>
 * </ol>
 * Lee el fichero en UTF-8 y cuenta las apariciones de la vocal indicada sin
 * distinguir entre mayusculas y minusculas basicas (las vocales acentuadas se
 * consideran caracteres distintos).
 */
public class ProcesadorFichero {

    public static void main(String[] args) {
        if (args.length < 3) {
            System.err.println("Uso: ProcesadorFichero <ruta_entrada> <vocal> <ruta_salida>");
            System.exit(1);
        }

        Path rutaEntrada = Path.of(args[0]).toAbsolutePath().normalize();
        String vocalTexto = args[1].trim().toUpperCase(Locale.ROOT);
        Path rutaSalida = Path.of(args[2]).toAbsolutePath().normalize();

        if (vocalTexto.length() != 1 || !"AEIOU".contains(vocalTexto)) {
            System.err.println("Error: vocal no valida '" + args[1] + "'. Debe ser A, E, I, O o U.");
            System.exit(2);
        }

        if (!Files.exists(rutaEntrada) || !Files.isRegularFile(rutaEntrada) || !Files.isReadable(rutaEntrada)) {
            System.err.println("Error: el fichero de entrada no existe o no es legible: " + rutaEntrada);
            System.exit(3);
        }

        char vocalMayus = vocalTexto.charAt(0);
        char vocalMinus = Character.toLowerCase(vocalMayus);

        try {
            long total = contarVocalEnFichero(rutaEntrada, vocalMayus, vocalMinus);
            escribirResultado(rutaSalida, rutaEntrada, vocalMayus, total);
        } catch (IOException e) {
            System.err.println("Error de E/S procesando la vocal " + vocalMayus + ": " + e.getMessage());
            System.exit(4);
        }
    }

    /**
     * Cuenta las apariciones de la vocal (mayuscula o minuscula basica) leyendo
     * el fichero en UTF-8 con buffer eficiente.
     *
     * @param rutaEntrada fichero de texto UTF-8
     * @param vocalMayus vocal en mayuscula ({@code 'A'..'U'})
     * @param vocalMinus vocal en minuscula ({@code 'a'..'u'})
     * @return numero total de apariciones
     * @throws IOException si falla la lectura
     */
    public static long contarVocalEnFichero(Path rutaEntrada, char vocalMayus, char vocalMinus) throws IOException {
        long contador = 0L;
        char[] buffer = new char[8192];
        try (BufferedReader lector = Files.newBufferedReader(rutaEntrada, StandardCharsets.UTF_8)) {
            int leidos;
            while ((leidos = lector.read(buffer)) != -1) {
                for (int i = 0; i < leidos; i++) {
                    char c = buffer[i];
                    if (c == vocalMayus || c == vocalMinus) {
                        contador++;
                    }
                }
            }
        }
        return contador;
    }

    private static void escribirResultado(Path rutaSalida, Path rutaEntrada, char vocal, long total) throws IOException {
        Path padre = rutaSalida.getParent();
        if (padre != null && !Files.exists(padre)) {
            Files.createDirectories(padre);
        }
        try (BufferedWriter escritor = Files.newBufferedWriter(
                rutaSalida,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            escritor.write("Vocal=" + vocal);
            escritor.newLine();
            escritor.write("Total=" + total);
            escritor.newLine();
            escritor.write("Fichero=" + rutaEntrada.getFileName());
            escritor.newLine();
        }
    }
}
