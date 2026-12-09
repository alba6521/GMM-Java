package es.ilerna.psp.gmm.util;

import java.util.Locale;

/*Enumera los sistemas operativos reconocidos por GMM-Java y proporciona utilidades de deteccion multiplataforma basadas en {@code os.name}.*/
public enum SistemaOperativo {
    WINDOWS("Windows"),
    LINUX("Linux"),
    OTRO("Otro (no soportado)");

    private final String etiqueta;

    SistemaOperativo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /*Devuelve la etiqueta legible del sistema operativo.*/
    public String getEtiqueta() {
        return etiqueta;
    }

    /* Detecta el sistema operativo actual a partir de la propiedad del sistema  */
    public static SistemaOperativo detectarActual() {
        return desdeNombre(System.getProperty("os.name", ""));
    }

    /*Clasifica un nombre de sistema operativo en {@code WINDOWS}, {@code LINUX} u {@code OTRO}.*/
    public static SistemaOperativo desdeNombre(String nombreOs) {
        if (nombreOs == null || nombreOs.isBlank()) {
            return OTRO;
        }
        String normalizado = nombreOs.toLowerCase(Locale.ROOT);
        if (normalizado.contains("win")) {
            return WINDOWS;
        }
        if (normalizado.contains("linux") || normalizado.contains("nix") || normalizado.contains("nux")) {
            return LINUX;
        }
        return OTRO;
    }

    /*Indica si el sistema operativo esta soportado para la ejecucion de comandos especificos de plataforma.*/
    public boolean esSoportado() {
        return this == WINDOWS || this == LINUX;
    }
}
