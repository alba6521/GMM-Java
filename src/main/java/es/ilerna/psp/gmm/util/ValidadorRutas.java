package es.ilerna.psp.gmm.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

/*Utilidades de validacion de rutas, directorios y ficheros antes de su uso en subprocesos u operaciones de E/S. */
public final class ValidadorRutas {

    private ValidadorRutas() {
    }

    /*Valida que la cadena represente una ruta valida y existente de directorio legible.*/
    public static Path validarDirectorioExistente(String rutaTexto) {
        if (rutaTexto == null || rutaTexto.isBlank()) {
            throw new IllegalArgumentException("La ruta del directorio no puede estar vacia.");
        }
        Path ruta = parsearRuta(rutaTexto.trim()).toAbsolutePath().normalize();
        if (!Files.exists(ruta)) {
            throw new IllegalArgumentException("El directorio no existe: " + ruta);
        }
        if (!Files.isDirectory(ruta)) {
            throw new IllegalArgumentException("La ruta no corresponde a un directorio: " + ruta);
        }
        if (!Files.isReadable(ruta)) {
            throw new IllegalArgumentException("No hay permisos de lectura sobre el directorio: " + ruta);
        }
        return ruta;
    }

    /*Valida que la cadena represente un fichero regular existente y legible.*/
    public static Path validarFicheroLegible(String rutaTexto) {
        if (rutaTexto == null || rutaTexto.isBlank()) {
            throw new IllegalArgumentException("La ruta del fichero no puede estar vacia.");
        }
        Path ruta = parsearRuta(rutaTexto.trim()).toAbsolutePath().normalize();
        if (!Files.exists(ruta)) {
            throw new IllegalArgumentException("El fichero no existe: " + ruta);
        }
        if (!Files.isRegularFile(ruta)) {
            throw new IllegalArgumentException("La ruta no corresponde a un fichero regular: " + ruta);
        }
        if (!Files.isReadable(ruta)) {
            throw new IllegalArgumentException("No hay permisos de lectura sobre el fichero: " + ruta);
        }
        return ruta;
    }

    /*Garantiza que el directorio indicado exista, creandolo si es necesario. */
    public static Path asegurarDirectorio(Path directorio) throws IOException {
        if (directorio == null) {
            throw new IllegalArgumentException("El directorio no puede ser nulo.");
        }
        Path normalizado = directorio.toAbsolutePath().normalize();
        if (!Files.exists(normalizado)) {
            Files.createDirectories(normalizado);
        } else if (!Files.isDirectory(normalizado)) {
            throw new IOException("Existe un fichero en lugar de un directorio: " + normalizado);
        }
        return normalizado;
    }

    /*Convierte texto a {@link Path} validando caracteres de ruta.*/
    public static Path parsearRuta(String rutaTexto) {
        try {
            return Paths.get(rutaTexto);
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("Ruta con formato invalido: " + rutaTexto, e);
        }
    }
}
