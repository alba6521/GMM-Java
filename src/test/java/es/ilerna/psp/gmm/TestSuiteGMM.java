package es.ilerna.psp.gmm;

import es.ilerna.psp.gmm.bernstein.AnalizadorBernstein;
import es.ilerna.psp.gmm.bernstein.ModuloBernsteinUI;
import es.ilerna.psp.gmm.bernstein.TareaBernstein;
import es.ilerna.psp.gmm.comunicacion.GestorFlujos;
import es.ilerna.psp.gmm.entorno.InformeSistema;
import es.ilerna.psp.gmm.entorno.MonitorSistema;
import es.ilerna.psp.gmm.planificacion.AlgoritmoPlanificacion;
import es.ilerna.psp.gmm.planificacion.BancoPruebasPlanificacion;
import es.ilerna.psp.gmm.planificacion.ModuloPlanificacionUI;
import es.ilerna.psp.gmm.planificacion.ProcesoPlanificacion;
import es.ilerna.psp.gmm.planificacion.ResultadoPlanificacion;
import es.ilerna.psp.gmm.planificacion.SimuladorCPU;
import es.ilerna.psp.gmm.procesos.BateriaCicloVida;
import es.ilerna.psp.gmm.procesos.CatalogoComandos;
import es.ilerna.psp.gmm.procesos.EjecutorProcesos;
import es.ilerna.psp.gmm.procesos.EstadoProceso;
import es.ilerna.psp.gmm.procesos.ResultadoProceso;
import es.ilerna.psp.gmm.util.GestorLogs;
import es.ilerna.psp.gmm.util.SistemaOperativo;
import es.ilerna.psp.gmm.worker.Lanzador;
import es.ilerna.psp.gmm.worker.ProcesadorFichero;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;

/**
 * Suite de verificacion integral y generador de evidencias para todos los
 * modulos de GMM-Java sin dependencias externas.
 */
public class TestSuiteGMM {

    private static int pruebasEjecutadas = 0;

    public static void main(String[] args) throws Exception {
        boolean generarEvidencias = args.length > 0 && "--generar-evidencias".equals(args[0]);

        GestorLogs gestorLogs = new GestorLogs();
        EjecutorProcesos ejecutor = new EjecutorProcesos(gestorLogs);

        System.out.println("=== INICIANDO VERIFICACION INTEGRAL GMM-JAVA ===");
        verificarModulo1();
        verificarModulo2(ejecutor);
        verificarModulo3(ejecutor);
        verificarModulo4(ejecutor, gestorLogs);
        Lanzador.InformeParalelo informeM5 = verificarModulo5(ejecutor, gestorLogs);
        AnalizadorBernstein.InformeBernstein informeM6 = verificarModulo6();
        verificarModulo7();

        System.out.println("\nTodas las verificaciones (" + pruebasEjecutadas + " aserciones) han pasado correctamente.");

        if (generarEvidencias) {
            exportarEvidencias(ejecutor, gestorLogs, informeM5, informeM6);
        }
    }

    private static void verificarModulo1() {
        MonitorSistema monitor = new MonitorSistema();
        InformeSistema inf = monitor.recopilarInforme();
        afirmar(inf.osNombre() != null && !inf.osNombre().isBlank(), "M1 osNombre presente");
        afirmar(inf.procesadoresDisponibles() >= 1, "M1 procesadores >= 1");
        afirmar(inf.memoriaTotalHeapBytes() > 0, "M1 totalMemory > 0");
        afirmar(inf.memoriaMaximaHeapBytes() > 0, "M1 maxMemory > 0");
        afirmar(SistemaOperativo.desdeNombre("Windows 11") == SistemaOperativo.WINDOWS, "M1 detecta Windows");
        afirmar(SistemaOperativo.desdeNombre("Ubuntu Linux") == SistemaOperativo.LINUX, "M1 detecta Linux");
        afirmar(SistemaOperativo.desdeNombre("macOS") == SistemaOperativo.OTRO, "M1 detecta Otro SO");
        System.out.println("[OK] Modulo 01 verificado.");
    }

    private static void verificarModulo2(EjecutorProcesos ejecutor) {
        CatalogoComandos cat = new CatalogoComandos(ejecutor);
        Path dir = Path.of("").toAbsolutePath().normalize();

        List<String> cmdWin = cat.construirComando(CatalogoComandos.Operacion.LISTAR_ARCHIVOS, SistemaOperativo.WINDOWS, null);
        afirmar(cmdWin.equals(List.of("cmd.exe", "/c", "dir")), "M2 comando dir Windows");
        List<String> cmdLin = cat.construirComando(CatalogoComandos.Operacion.LISTAR_ARCHIVOS, SistemaOperativo.LINUX, "/tmp");
        afirmar(cmdLin.equals(List.of("ls", "-la", "/tmp")), "M2 comando ls Linux con arg dinamico");
        List<String> cmdOtro = cat.construirComando(CatalogoComandos.Operacion.INFO_RED, SistemaOperativo.OTRO, null);
        afirmar(cmdOtro.isEmpty(), "M2 bloquea comando especifico en SO no soportado");

        ResultadoProceso rOk = cat.ejecutarOperacion(CatalogoComandos.Operacion.CLASE_JAVA_AUXILIAR, dir, "test-m2");
        afirmar(rOk.estado() == EstadoProceso.COMPLETADO && Integer.valueOf(0).equals(rOk.codigoSalida()), "M2 clase auxiliar OK");

        ResultadoProceso rInex = cat.ejecutarOperacion(CatalogoComandos.Operacion.PRUEBA_COMANDO_INEXISTENTE, dir, null);
        afirmar(cat.diagnosticarResultado(rInex, SistemaOperativo.detectarActual()) == CatalogoComandos.CategoriaErrorM2.NO_PUEDE_INICIARSE,
                "M2 distingue programa que no puede iniciarse");

        ResultadoProceso rErr = cat.ejecutarOperacion(CatalogoComandos.Operacion.PRUEBA_CODIGO_ERROR, dir, null);
        afirmar(cat.diagnosticarResultado(rErr, SistemaOperativo.detectarActual()) == CatalogoComandos.CategoriaErrorM2.CODIGO_SALIDA_ERROR,
                "M2 distingue codigo de error");
        System.out.println("[OK] Modulo 02 verificado.");
    }

    private static void verificarModulo3(EjecutorProcesos ejecutor) {
        BateriaCicloVida bateria = new BateriaCicloVida(ejecutor);
        Path dir = Path.of("").toAbsolutePath().normalize();
        List<ResultadoProceso> res = bateria.ejecutarBateriaCompleta(dir);
        afirmar(res.size() == 6, "M3 bateria de 6 procesos");
        afirmar(res.get(0).estado() == EstadoProceso.COMPLETADO, "M3 caso 1 completado");
        afirmar(res.get(1).estado() == EstadoProceso.COMPLETADO, "M3 caso 2 Java OK");
        afirmar(res.get(2).estado() == EstadoProceso.NO_INICIADO, "M3 caso 3 ejecutable inexistente");
        afirmar(res.get(3).estado() == EstadoProceso.ERROR, "M3 caso 4 exit code != 0");
        afirmar(res.get(4).estado() == EstadoProceso.TIMEOUT, "M3 caso 5 timeout");
        afirmar(res.get(5).estado() == EstadoProceso.ERROR && Integer.valueOf(42).equals(res.get(5).codigoSalida()),
                "M3 caso 6 System.exit(42)");

        ResultadoProceso cancel = bateria.ejecutarDemoCancelacionManual(dir);
        afirmar(cancel.estado() == EstadoProceso.CANCELADO, "M3 cancelacion manual");
        System.out.println("[OK] Modulo 03 verificado.");
    }

    private static void verificarModulo4(EjecutorProcesos ejecutor, GestorLogs gestorLogs) throws IOException {
        GestorFlujos gf = new GestorFlujos(ejecutor, gestorLogs);
        String stdout = gf.demostrarCapturaStdout();
        afirmar(stdout.contains("ClaseAuxiliarDemo"), "M4.1 captura stdout");

        ResultadoProceso err = gf.demostrarCapturaErrores();
        afirmar(err.salidaError().contains("STDERR"), "M4.2 captura stderr");

        ResultadoProceso comb = gf.demostrarCombinacionFlujos();
        afirmar(comb.salidaEstandar().contains("[STDOUT]") && comb.salidaEstandar().contains("[STDERR]"),
                "M4.3 redirectErrorStream(true)");

        GestorFlujos.ResumenFicherosM4 fichs = gf.demostrarRegistroEnFicheros(Path.of("logs"));
        afirmar(fichs.contenidoSalida().contains("Primera escritura") && fichs.contenidoSalida().contains("Segunda escritura"),
                "M4.4 sobrescritura y anexion");
        afirmar(fichs.contenidoErrores().contains("STDERR"), "M4.4 errores en fichero independiente");

        List<String> ecoResp = gf.comunicarConEcoLector(List.of("uno", "dos"), true);
        afirmar(ecoResp.stream().anyMatch(s -> s.contains("UNO")) && ecoResp.stream().anyMatch(s -> s.contains("Total mensajes procesados: 2")),
                "M4.5 EcoLector con FIN");

        List<String> ecoEof = gf.comunicarConEcoLector(List.of("cierre-eof"), false);
        afirmar(ecoEof.stream().anyMatch(s -> s.contains("CIERRE-EOF")), "M4.5 EcoLector cierre por EOF");

        ResultadoProceso inh = gf.demostrarHerenciaConsola();
        afirmar(inh.estado() == EstadoProceso.COMPLETADO, "M4.6 inheritIO");
        System.out.println("[OK] Modulo 04 verificado.");
    }

    private static Lanzador.InformeParalelo verificarModulo5(EjecutorProcesos ejecutor, GestorLogs gestorLogs) throws IOException {
        // Verificar que las vocales acentuadas no se cuentan como vocal basica
        Path temp = Files.createTempFile("gmm_vocales_", ".txt");
        try {
            Files.writeString(temp, "AaáEeéIiíOoóUuú", StandardCharsets.UTF_8);
            afirmar(ProcesadorFichero.contarVocalEnFichero(temp, 'A', 'a') == 2L, "M5 vocales acentuadas excluidas");
        } finally {
            Files.deleteIfExists(temp);
        }

        Lanzador lanzador = new Lanzador(ejecutor, gestorLogs);
        Lanzador.InformeParalelo inf = lanzador.ejecutarAnalisis("datos/texto_prueba.txt", Path.of("resultados"));
        afirmar(inf.resultadosVocales().size() == 5, "M5 lanza 5 procesos");
        afirmar(inf.operacionCompletada(), "M5 operacion completada");
        afirmar(inf.coincideReferencia(), "M5 recuentos coinciden con referencia");
        afirmar(Files.exists(Path.of("resultados/Resultado_A.txt")), "M5 Resultado_A.txt generado");
        afirmar(Files.exists(Path.of("resultados/Errores_A.txt")), "M5 Errores_A.txt generado");
        System.out.println("[OK] Modulo 05 verificado.");
        return inf;
    }

    private static AnalizadorBernstein.InformeBernstein verificarModulo6() {
        AnalizadorBernstein ab = new AnalizadorBernstein();
        List<TareaBernstein> ejemplo = ab.obtenerEjemploCuatroTareas();
        AnalizadorBernstein.InformeBernstein inf = ab.analizarConjunto(ejemplo);
        // T1(L={a,b}, E={x}), T2(L={x,c}, E={y}) -> RAW en x
        // T1(L={a,b}, E={x}), T3(L={d}, E={a}) -> WAR en a
        // T2(L={x,c}, E={y}), T4(L={e}, E={z,y}) -> WAW en y
        afirmar(inf.aristasGrafo().size() == 3, "M6 detecta exactamente 3 conflictos (RAW, WAR, WAW)");
        afirmar(inf.matrizCompatibilidad()[0][1].equals("NO(RAW)"), "M6 T1-T2 RAW");
        afirmar(inf.matrizCompatibilidad()[0][2].equals("NO(WAR)"), "M6 T1-T3 WAR");
        afirmar(inf.matrizCompatibilidad()[1][3].equals("NO(WAW)"), "M6 T2-T4 WAW");
        afirmar(inf.matrizCompatibilidad()[0][3].equals("SI"), "M6 T1-T4 compatible");

        // Verificar que tareas sin interseccion sean todas compatibles
        List<TareaBernstein> indep = List.of(
                new TareaBernstein("A", Set.of("r1"), Set.of("w1")),
                new TareaBernstein("B", Set.of("r2"), Set.of("w2"))
        );
        afirmar(ab.analizarConjunto(indep).aristasGrafo().isEmpty(), "M6 tareas independientes sin aristas");
        System.out.println("[OK] Modulo 06 verificado.");
        return inf;
    }

    private static void verificarModulo7() {
        SimuladorCPU sim = new SimuladorCPU();
        BancoPruebasPlanificacion banco = new BancoPruebasPlanificacion(sim);
        List<BancoPruebasPlanificacion.CasoPrueba> casos = banco.obtenerCasos();
        afirmar(casos.size() == 10, "M7 banco con 8 pruebas oficiales + 2 propias");

        // Prueba 01: FCFS
        ResultadoPlanificacion p1 = sim.simular(casos.get(0).procesos(), AlgoritmoPlanificacion.FCFS, null);
        afirmarCerca(p1.tiempoEsperaMedio(), 3.5, "M7 Prueba 01 FCFS espera media = 3.5");
        afirmarCerca(p1.tiempoRetornoMedio(), 6.0, "M7 Prueba 01 FCFS retorno medio = 6.0");

        // Prueba 02: SJF
        ResultadoPlanificacion p2 = sim.simular(casos.get(1).procesos(), AlgoritmoPlanificacion.SJF, null);
        afirmarCerca(p2.tiempoEsperaMedio(), 4.0, "M7 Prueba 02 SJF espera media = 4.0");
        afirmarCerca(p2.tiempoRetornoMedio(), 8.0, "M7 Prueba 02 SJF retorno medio = 8.0");

        // Prueba 03: RR q=2 (verifica regla llegada antes de reencolar en t=2)
        ResultadoPlanificacion p3 = sim.simular(casos.get(2).procesos(), AlgoritmoPlanificacion.ROUND_ROBIN, 2);
        afirmarCerca(p3.tiempoEsperaMedio(), 13.0 / 3.0, "M7 Prueba 03 RR q=2 espera media = 4.33");
        afirmarCerca(p3.tiempoRetornoMedio(), 8.0, "M7 Prueba 03 RR q=2 retorno medio = 8.0");
        afirmarCerca(p3.tiempoRespuestaMedio(), 1.0, "M7 Prueba 03 RR q=2 respuesta media = 1.0");

        // Prueba 04: Prioridades sin expropiacion
        ResultadoPlanificacion p4 = sim.simular(casos.get(3).procesos(), AlgoritmoPlanificacion.PRIORIDAD_NO_EXPROPIATIVA, null);
        afirmarCerca(p4.tiempoEsperaMedio(), 3.5, "M7 Prueba 04 Prioridad no exprop. espera = 3.5");

        // Prueba 05: Prioridades con expropiacion
        ResultadoPlanificacion p5 = sim.simular(casos.get(4).procesos(), AlgoritmoPlanificacion.PRIORIDAD_EXPROPIATIVA, null);
        afirmarCerca(p5.tiempoEsperaMedio(), 3.0, "M7 Prueba 05 Prioridad exprop. espera = 3.0");

        // Prueba 08: SRTF
        ResultadoPlanificacion p8 = sim.simular(casos.get(7).procesos(), AlgoritmoPlanificacion.SRTF, null);
        afirmarCerca(p8.tiempoEsperaMedio(), 2.5, "M7 Prueba 08 SRTF espera = 2.5");

        // Prueba 09: CPU inactiva
        ResultadoPlanificacion p9 = sim.simular(casos.get(8).procesos(), AlgoritmoPlanificacion.FCFS, null);
        afirmar(p9.segmentosGantt().stream().anyMatch(s -> s.cpuInactiva()), "M7 Prueba 09 contiene intervalos IDLE");

        // Prueba 10: Llegadas simultaneas y comparador de 6 algoritmos
        List<ResultadoPlanificacion> comp = sim.compararTodos(casos.get(9).procesos(), 2);
        afirmar(comp.size() == 6, "M7 comparador ejecuta los 6 algoritmos");
        System.out.println("[OK] Modulo 07 verificado.");
    }

    private static void exportarEvidencias(
            EjecutorProcesos ejecutor,
            GestorLogs gestorLogs,
            Lanzador.InformeParalelo informeM5,
            AnalizadorBernstein.InformeBernstein informeM6
    ) throws IOException {
        Path dirEvidencias = Path.of("evidencias");
        Path dirDatosPlan = Path.of("datos", "planificacion");

        // Evidencia M1
        MonitorSistema monitor = new MonitorSistema();
        InformeSistema inf = monitor.recopilarInforme();
        StringBuilder m1 = new StringBuilder();
        m1.append("MODULO 01 - MONITOR DE ENTORNO\n");
        m1.append("SO: ").append(inf.osNombre()).append(" (").append(inf.osVersion()).append(" / ").append(inf.osArquitectura()).append(")\n");
        m1.append("Java: ").append(inf.javaVersion()).append(" (").append(inf.javaVendor()).append(")\n");
        m1.append("Dir trabajo: ").append(inf.directorioTrabajo()).append("\n");
        m1.append("Dir usuario: ").append(inf.directorioUsuario()).append("\n");
        m1.append("Dir temporal: ").append(inf.directorioTemporal()).append("\n");
        m1.append("Procesadores: ").append(inf.procesadoresDisponibles()).append("\n");
        m1.append("Heap total: ").append(MonitorSistema.formatearMiB(inf.memoriaTotalHeapBytes())).append("\n");
        m1.append("Heap libre: ").append(MonitorSistema.formatearMiB(inf.memoriaLibreHeapBytes())).append("\n");
        m1.append("Heap maximo: ").append(MonitorSistema.formatearMiB(inf.memoriaMaximaHeapBytes())).append("\n");
        inf.variablesEntorno().forEach((k, v) -> m1.append(k).append("=").append(v).append("\n"));
        GestorLogs.guardarTextoUtf8(dirEvidencias, "evidencia_m1_entorno.txt", m1.toString());

        // Evidencia M2-M3: historial completo de procesos ejecutados en la verificacion
        StringBuilder hist = new StringBuilder();
        hist.append("HISTORIAL DE EJECUCIONES (MODULOS 02, 03, 04 Y 05)\n");
        hist.append("----------------------------------------------------------------------------------------------------\n");
        for (ResultadoProceso r : ejecutor.getHistorial()) {
            hist.append(String.format("PID=%-7s | Inicio=%s | Fin=%s | Dur=%5d ms | Salida=%-4s | Estado=%-11s | %s%n",
                    r.getPidTexto(), r.getInicioFormateado(), r.getFinFormateado(), r.duracionMs(),
                    r.getCodigoSalidaTexto(), r.estado().getEtiqueta(), r.comandoTexto()));
        }
        GestorLogs.guardarTextoUtf8(dirEvidencias, "evidencia_m2_m3_historial_procesos.txt", hist.toString());

        // Evidencia M5: informe y copia de Resultado_X.txt / Errores_X.txt
        StringBuilder m5 = new StringBuilder();
        m5.append("MODULO 05 - PROCESAMIENTO PARALELO\n");
        m5.append("Fichero: ").append(informeM5.ficheroEntrada().getFileName()).append("\n");
        m5.append(String.format("Tiempo secuencial : %.2f ms%n", informeM5.getTiempoSecuencialMs()));
        m5.append(String.format("Tiempo concurrente: %.2f ms%n", informeM5.getTiempoConcurrenteMs()));
        m5.append("Coincide referencia: ").append(informeM5.coincideReferencia()).append("\n");
        for (Lanzador.ResultadoVocal rv : informeM5.resultadosVocales()) {
            m5.append(String.format("%c -> %s | PID=%s | Salida=%s | Recuento=%s (Ref=%d)%n",
                    rv.vocal(), rv.ficheroSalida().getFileName(), rv.pid(), rv.codigoSalida(),
                    rv.recuento(), informeM5.recuentoReferencia().get(rv.vocal())));
            if (Files.exists(rv.ficheroSalida())) {
                Files.copy(rv.ficheroSalida(), dirEvidencias.resolve(rv.ficheroSalida().getFileName()),
                        StandardCopyOption.REPLACE_EXISTING);
            }
            if (Files.exists(rv.ficheroError())) {
                Files.copy(rv.ficheroError(), dirEvidencias.resolve(rv.ficheroError().getFileName()),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        }
        GestorLogs.guardarTextoUtf8(dirEvidencias, "evidencia_m5_paralelo.txt", m5.toString());

        // Evidencia M6: Bernstein (capturando salida estandar de ModuloBernsteinUI.mostrarInforme)
        java.io.ByteArrayOutputStream baos6 = new java.io.ByteArrayOutputStream();
        java.io.PrintStream prevOut = System.out;
        try (java.io.PrintStream ps6 = new java.io.PrintStream(baos6, true, StandardCharsets.UTF_8)) {
            System.setOut(ps6);
            ModuloBernsteinUI.mostrarInforme(informeM6);
        } finally {
            System.setOut(prevOut);
        }
        GestorLogs.guardarTextoUtf8(dirEvidencias, "evidencia_m6_bernstein.txt", baos6.toString(StandardCharsets.UTF_8));

        // Evidencia M7: 10 casos + comparativa global
        SimuladorCPU sim = new SimuladorCPU();
        BancoPruebasPlanificacion banco = new BancoPruebasPlanificacion(sim);
        banco.exportarTodo(dirDatosPlan, dirEvidencias);

        java.io.ByteArrayOutputStream baos7 = new java.io.ByteArrayOutputStream();
        try (java.io.PrintStream ps7 = new java.io.PrintStream(baos7, true, StandardCharsets.UTF_8)) {
            System.setOut(ps7);
            ModuloPlanificacionUI.imprimirTablaComparativa(
                    sim.compararTodos(banco.obtenerCasos().get(3).procesos(), 2));
        } finally {
            System.setOut(prevOut);
        }
        GestorLogs.guardarTextoUtf8(dirEvidencias, "evidencia_m7_comparador.txt", baos7.toString(StandardCharsets.UTF_8));
        gestorLogs.registrar("EVIDENCIAS", "Exportadas todas las evidencias en 'evidencias/'.");
        System.out.println("[OK] Evidencias generadas en 'evidencias/' y 'datos/planificacion/'.");
    }

    private static void afirmar(boolean condicion, String descripcion) {
        pruebasEjecutadas++;
        if (!condicion) {
            throw new AssertionError("Fallo en verificacion: " + descripcion);
        }
    }

    private static void afirmarCerca(double actual, double esperado, String descripcion) {
        pruebasEjecutadas++;
        if (Math.abs(actual - esperado) > 0.01) {
            throw new AssertionError(String.format("Fallo en %s: esperado=%.4f, actual=%.4f",
                    descripcion, esperado, actual));
        }
    }
}
