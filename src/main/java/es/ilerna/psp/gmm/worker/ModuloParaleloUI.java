package es.ilerna.psp.gmm.worker;

import es.ilerna.psp.gmm.ui.ConsolaHelper;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Interfaz de consola para el Modulo 05 (Procesamiento paralelo de ficheros).
 */
public class ModuloParaleloUI {

    private static final String RUTA_DEFECTO = "datos/texto_prueba.txt";
    private static final Path DIR_RESULTADOS = Path.of("resultados");

    private final ConsolaHelper consola;
    private final Lanzador lanzador;

    public ModuloParaleloUI(ConsolaHelper consola, Lanzador lanzador) {
        this.consola = consola;
        this.lanzador = lanzador;
    }

    /**
     * Ejecuta el flujo interactivo del Modulo 05 solicitando el fichero de entrada
     * (con valor por defecto) y presentando el resumen comparativo.
     */
    public void ejecutar() {
        consola.mostrarCabecera("MODULO 05 | PROCESAMIENTO PARALELO DE FICHEROS");
        System.out.println("Fichero por defecto: " + RUTA_DEFECTO);
        String entrada = consola.leerTextoOpcional("Ruta del fichero a analizar (Enter para usar el fichero por defecto): ");
        String rutaFinal = entrada.isBlank() ? RUTA_DEFECTO : entrada;

        try {
            System.out.println("\nEjecutando carga de trabajo secuencial y concurrente (5 procesos Java)...");
            Lanzador.InformeParalelo informe = lanzador.ejecutarAnalisis(rutaFinal, DIR_RESULTADOS);
            imprimirInforme(informe);
        } catch (IllegalArgumentException | IOException e) {
            System.out.println("Error en el Modulo 05: " + e.getMessage());
        }
        consola.pausar();
    }

    /**
     * Imprime el informe con el formato especificado en el enunciado del proyecto.
     *
     * @param informe resultado del analisis paralelo
     */
    public static void imprimirInforme(Lanzador.InformeParalelo informe) {
        System.out.println("\nANALISIS DEL FICHERO\n");
        System.out.println("Fichero: " + informe.ficheroEntrada().getFileName()
                + " (" + informe.ficheroEntrada().toAbsolutePath() + ")");
        System.out.println("Procesos lanzados: " + informe.resultadosVocales().size() + "\n");

        for (Lanzador.ResultadoVocal rv : informe.resultadosVocales()) {
            String estadoTexto = (rv.codigoSalida() != null && rv.codigoSalida() == 0) ? "Finalizado" : rv.estado().getEtiqueta();
            System.out.printf("%c -> %-15s | %-10s | PID=%-7s | Salida=%s | Recuento=%s (Ref=%d)%n",
                    rv.vocal(),
                    rv.ficheroSalida().getFileName(),
                    estadoTexto,
                    rv.pid() != null ? rv.pid() : "N/A",
                    rv.codigoSalida() != null ? rv.codigoSalida() : "N/A",
                    rv.recuento() != null ? rv.recuento() : "N/A",
                    informe.recuentoReferencia().getOrDefault(rv.vocal(), 0L));
        }

        System.out.println();
        System.out.printf("Tiempo secuencial : %.2f ms (%d ns)%n",
                informe.getTiempoSecuencialMs(), informe.tiempoSecuencialNs());
        System.out.printf("Tiempo concurrente: %.2f ms (%d ns)%n",
                informe.getTiempoConcurrenteMs(), informe.tiempoConcurrenteNs());
        System.out.println();
        System.out.println("Comprobacion secuencial de referencia: "
                + (informe.coincideReferencia() ? "COINCIDE AL 100%" : "DISCREPANCIA DETECTADA"));
        System.out.println("Estado de la operacion: "
                + (informe.operacionCompletada() ? "COMPLETADA" : "CON INCIDENCIAS"));

        System.out.println("\nNota tecnica sobre rendimiento:");
        System.out.println("La ejecucion concurrente mediante multiples procesos no siempre supera a la secuencial");
        System.out.println("porque cada subproceso implica arrancar una JVM independiente (coste de creacion),");
        System.out.println("si el fichero es pequeno el tiempo de lectura es inferior al arranque de la JVM,");
        System.out.println("y los cinco procesos compiten por los mismos nucleos de CPU y ancho de banda de disco.");
    }
}
