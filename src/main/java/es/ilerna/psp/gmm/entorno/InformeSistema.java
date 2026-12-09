package es.ilerna.psp.gmm.entorno;

import es.ilerna.psp.gmm.util.SistemaOperativo;

import java.util.Map;

/** Contenedor inmutable con la informacion recopilada del sistema operativo, la maquina virtual Java (JVM) y las variables de entorno relevantes.*/
public record InformeSistema(
        SistemaOperativo tipoSistema,
        String osNombre,
        String osVersion,
        String osArquitectura,
        String javaVersion,
        String javaVendor,
        String directorioTrabajo,
        String directorioUsuario,
        String directorioTemporal,
        int procesadoresDisponibles,
        long memoriaTotalHeapBytes,
        long memoriaLibreHeapBytes,
        long memoriaMaximaHeapBytes,
        Map<String, String> variablesEntorno
) {
}
