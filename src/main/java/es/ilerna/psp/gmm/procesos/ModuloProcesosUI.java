package es.ilerna.psp.gmm.procesos;

import es.ilerna.psp.gmm.ui.ConsolaHelper;
import es.ilerna.psp.gmm.util.SistemaOperativo;
import es.ilerna.psp.gmm.util.ValidadorRutas;

import java.nio.file.Path;
import java.util.List;

/*Interfaz de consola para los Modulos 02 (Ejecutor multiplataforma de comandos) y 03 (Control del ciclo de vida de los procesos).*/
public class ModuloProcesosUI {

    private final ConsolaHelper consola;
    private final EjecutorProcesos ejecutor;
    private final CatalogoComandos catalogo;
    private final BateriaCicloVida bateria;

    public ModuloProcesosUI(ConsolaHelper consola, EjecutorProcesos ejecutor) {
        this.consola = consola;
        this.ejecutor = ejecutor;
        this.catalogo = new CatalogoComandos(ejecutor);
        this.bateria = new BateriaCicloVida(ejecutor);
    }

    /*Ejecuta el menu del Modulo 02 (Ejecutor multiplataforma de comandos).*/
    public void ejecutarModulo2() {
        boolean volver = false;
        Path directorioActual = Path.of("").toAbsolutePath().normalize();

        while (!volver) {
            consola.mostrarCabecera("MODULO 02 | EJECUTOR MULTIPLATAFORMA DE COMANDOS");
            SistemaOperativo os = SistemaOperativo.detectarActual();
            System.out.println("Sistema detectado   : " + os.getEtiqueta() + " (" + System.getProperty("os.name") + ")");
            System.out.println("Directorio de trabajo: " + directorioActual);
            if (!os.esSoportado()) {
                System.out.println("AVISO: Plataforma no soportada para comandos especificos de Windows/Linux.");
            }
            System.out.println();

            CatalogoComandos.Operacion[] ops = CatalogoComandos.Operacion.values();
            for (int i = 0; i < ops.length; i++) {
                System.out.printf("[%d] %s%n", i + 1, ops[i].getDescripcion());
            }
            System.out.println("[8] Cambiar directorio de trabajo");
            System.out.println("[0] Volver al menu principal");

            int opcion = consola.leerEnteroEnRango("\nSeleccione una opcion: ", 0, 8);
            if (opcion == 0) {
                volver = true;
                continue;
            }
            if (opcion == 8) {
                directorioActual = solicitarDirectorio(directorioActual);
                continue;
            }

            CatalogoComandos.Operacion seleccionada = ops[opcion - 1];
            String argExtra = "";
            if (seleccionada == CatalogoComandos.Operacion.LISTAR_ARCHIVOS
                    || seleccionada == CatalogoComandos.Operacion.CLASE_JAVA_AUXILIAR) {
                argExtra = consola.leerTextoOpcional("Argumento dinamico opcional (Enter para omitir): ");
            }

            ResultadoProceso resultado = catalogo.ejecutarOperacion(seleccionada, directorioActual, argExtra);
            mostrarResultadoM2(resultado, os);
            consola.pausar();
        }
    }

    /*Ejecuta el menu del Modulo 03 (Control del ciclo de vida de los procesos). */
    public void ejecutarModulo3() {
        boolean volver = false;
        Path directorioActual = Path.of("").toAbsolutePath().normalize();

        while (!volver) {
            consola.mostrarCabecera("MODULO 03 | CONTROL DEL CICLO DE VIDA DE PROCESOS");
            System.out.println("Directorio de trabajo: " + directorioActual);
            System.out.println();
            System.out.println("[1] Ejecutar bateria completa (6 casos de ciclo de vida)");
            System.out.println("[2] Ejecutar demostracion de cancelacion manual (destroy / destroyForcibly)");
            System.out.println("[3] Mostrar historial de procesos de la sesion");
            System.out.println("[0] Volver al menu principal");

            int opcion = consola.leerEnteroEnRango("\nSeleccione una opcion: ", 0, 3);
            switch (opcion) {
                case 1 -> {
                    List<ResultadoProceso> resultados = bateria.ejecutarBateriaCompleta(directorioActual);
                    consola.mostrarSubtitulo("RESUMEN DE LA BATERIA DE PROCESOS (M3.4)");
                    imprimirTablaHistorial(resultados);
                    consola.pausar();
                }
                case 2 -> {
                    consola.mostrarSubtitulo("DEMOSTRACION DE CANCELACION MANUAL");
                    ResultadoProceso res = bateria.ejecutarDemoCancelacionManual(directorioActual);
                    imprimirTablaHistorial(List.of(res));
                    consola.pausar();
                }
                case 3 -> {
                    consola.mostrarSubtitulo("HISTORIAL COMPLETO DE PROCESOS EJECUTADOS");
                    imprimirTablaHistorial(ejecutor.getHistorial());
                    consola.pausar();
                }
                case 0 -> volver = true;
            }
        }
    }

    private Path solicitarDirectorio(Path actual) {
        String ruta = consola.leerTextoOpcional("Introduzca ruta de directorio existente (Enter para mantener actual): ");
        if (ruta.isBlank()) {
            return actual;
        }
        try {
            Path validado = ValidadorRutas.validarDirectorioExistente(ruta);
            System.out.println("Directorio validado y accesible: " + validado);
            return validado;
        } catch (IllegalArgumentException e) {
            System.out.println("Error de validacion: " + e.getMessage());
            return actual;
        }
    }

    private void mostrarResultadoM2(ResultadoProceso res, SistemaOperativo os) {
        CatalogoComandos.CategoriaErrorM2 categoria = catalogo.diagnosticarResultado(res, os);
        consola.mostrarSubtitulo("RESULTADO DE EJECUCION (MODULO 02)");
        System.out.println("Comando ejecutado     : " + res.comandoTexto());
        System.out.println("Directorio de trabajo : " + res.directorioTrabajo());
        System.out.println("PID                   : " + res.getPidTexto());
        System.out.println("Estado                : " + res.estado().getEtiqueta());
        System.out.println("Codigo de salida      : " + res.getCodigoSalidaTexto());
        System.out.println("Duracion              : " + res.duracionMs() + " ms");
        System.out.println("Diagnostico (M2.4)    : " + categoria.getDescripcion());
        if (res.mensajeError() != null && !res.mensajeError().isBlank()) {
            System.out.println("Detalle               : " + res.mensajeError());
        }
        if (res.salidaEstandar() != null && !res.salidaEstandar().isBlank()) {
            System.out.println("\n--- Salida estandar ---");
            System.out.print(res.salidaEstandar());
            if (!res.salidaEstandar().endsWith("\n")) {
                System.out.println();
            }
        }
        if (res.salidaError() != null && !res.salidaError().isBlank()) {
            System.out.println("\n--- Salida de error ---");
            System.out.print(res.salidaError());
            if (!res.salidaError().endsWith("\n")) {
                System.out.println();
            }
        }
    }

    /* Imprime una tabla resumen del historial de ejecuciones con los campos de M3.4.*/
    public static void imprimirTablaHistorial(List<ResultadoProceso> resultados) {
        if (resultados == null || resultados.isEmpty()) {
            System.out.println("No hay ejecuciones registradas en la sesion actual.");
            return;
        }
        System.out.printf("%-8s %-12s %-12s %-9s %-8s %-12s %s%n",
                "PID", "Inicio", "Fin", "Dur(ms)", "Salida", "Estado", "Comando");
        System.out.println(ConsolaHelper.LINEA_DOBLE + "----------------------------");
        for (ResultadoProceso r : resultados) {
            String cmdCorto = r.comandoTexto().length() > 45
                    ? r.comandoTexto().substring(0, 42) + "..."
                    : r.comandoTexto();
            System.out.printf("%-8s %-12s %-12s %-9d %-8s %-12s %s%n",
                    r.getPidTexto(),
                    r.getInicioFormateado(),
                    r.getFinFormateado(),
                    r.duracionMs(),
                    r.getCodigoSalidaTexto(),
                    r.estado().getEtiqueta(),
                    cmdCorto);
        }
    }
}
