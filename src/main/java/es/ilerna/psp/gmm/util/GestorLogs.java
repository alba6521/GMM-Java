package es.ilerna.psp.gmm.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/*Gestiona el registro persistente de eventos y ejecuciones de GMM-Java en ficheros UTF-8 bajo el directorio {@code logs/}. */
public class GestorLogs {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Path DIRECTORIO_LOGS = Path.of("logs");
    private static final Path FICHERO_LOG_GENERAL = DIRECTORIO_LOGS.resolve("gmm_ejecuciones.log");

    private final Path ficheroLog;

    /*Crea un gestor apuntando al fichero de log general {@code logs/gmm_ejecuciones.log}.*/
    public GestorLogs() {
        this(FICHERO_LOG_GENERAL);
    }

    /*Crea un gestor apuntando a un fichero de log especifico.*/
    public GestorLogs(Path ficheroLog) {
        this.ficheroLog = ficheroLog;
    }

    /*Registra una linea con marca temporal en el fichero de log en codificacion UTF-8.*/
    public synchronized void registrar(String modulo, String mensaje) {
        try {
            Path padre = ficheroLog.toAbsolutePath().normalize().getParent();
            if (padre != null) {
                ValidadorRutas.asegurarDirectorio(padre);
            }
            String marcaTiempo = LocalDateTime.now().format(FORMATO_FECHA);
            String linea = String.format("[%s] [%s] %s%n", marcaTiempo, modulo, mensaje);
            Files.writeString(
                    ficheroLog,
                    linea,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException e) {
            System.err.println("Aviso: no se pudo escribir en el fichero de log (" + ficheroLog + "): " + e.getMessage());
        }
    }

    /*Lee todas las lineas registradas en el fichero de log actual.*/
    public synchronized List<String> leerLineas() {
        if (!Files.exists(ficheroLog)) {
            return Collections.emptyList();
        }
        try {
            return Files.readAllLines(ficheroLog, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Error al leer el fichero de log: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    /*Guarda un texto completo en un fichero dentro de un directorio dado usando UTF-8.*/
    public static Path guardarTextoUtf8(Path directorio, String nombreFichero, String contenido) throws IOException {
        Path dirValidado = ValidadorRutas.asegurarDirectorio(directorio);
        Path destino = dirValidado.resolve(nombreFichero);
        Files.writeString(destino, contenido, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        return destino;
    }

    /*Devuelve la ruta del fichero de log configurado.*/
    public Path getFicheroLog() {
        return ficheroLog.toAbsolutePath().normalize();
    }
}
