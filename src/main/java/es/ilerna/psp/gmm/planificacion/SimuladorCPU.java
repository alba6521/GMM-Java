package es.ilerna.psp.gmm.planificacion;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/* Motor de simulacion del Modulo 07 para los seis algoritmos de planificacion de CPU obligatorios: FCFS, SJF, SRTF, Round Robin, Prioridades sin expropiacion y Prioridades con expropiacion.*/
public class SimuladorCPU {

    /*Ejecuta la simulacion del algoritmo indicado sobre un conjunto de procesos.*/
    public ResultadoPlanificacion simular(
            List<ProcesoPlanificacion> procesosEntrada,
            AlgoritmoPlanificacion algoritmo,
            Integer quantum
    ) {
        validarEntrada(procesosEntrada, algoritmo, quantum);

        List<EstadoEjecucion> estados = new ArrayList<>();
        for (ProcesoPlanificacion p : procesosEntrada) {
            estados.add(new EstadoEjecucion(p));
        }
        estados.sort(Comparator.comparing(e -> e.proceso, ProcesoPlanificacion.COMPARADOR_LLEGADA_E_ID));

        List<BloqueTemp> bloques = new ArrayList<>();
        Deque<EstadoEjecucion> colaRR = new ArrayDeque<>();
        Set<String> idsYaIniciadosAntes = new HashSet<>();

        int totalProcesos = estados.size();
        int completados = 0;
        int tiempo = 0;
        int indiceProximoLlegar = 0;

        List<EstadoEjecucion> disponibles = new ArrayList<>();
        EstadoEjecucion actual = null;
        EstadoEjecucion pendienteReencolarRR = null;
        int quantumConsumido = 0;

        while (completados < totalProcesos) {
            // 1. Incorporar llegadas en el instante t (ordenadas por criterio estable llegada + ID)
            while (indiceProximoLlegar < totalProcesos
                    && estados.get(indiceProximoLlegar).proceso.getTiempoLlegada() <= tiempo) {
                EstadoEjecucion recienLlegado = estados.get(indiceProximoLlegar++);
                disponibles.add(recienLlegado);
                colaRR.addLast(recienLlegado);
            }

            // 2. Regla especifica RR (M7.2): reencolar al proceso que agoto su quantum DESPUES
            //    de encolar los procesos que llegan en ese mismo instante de finalizacion.
            EstadoEjecucion salienteRR = null;
            if (algoritmo == AlgoritmoPlanificacion.ROUND_ROBIN && pendienteReencolarRR != null) {
                salienteRR = pendienteReencolarRR;
                colaRR.addLast(pendienteReencolarRR);
                pendienteReencolarRR = null;
                actual = null;
                quantumConsumido = 0;
            }

            // 3. Seleccionar o expropiar segun el algoritmo
            EstadoEjecucion elegido = seleccionarProceso(algoritmo, actual, disponibles, colaRR);

            // Detectar si el proceso previo fue interrumpido por otro proceso (expropiacion o fin de quantum)
            EstadoEjecucion previo = (salienteRR != null) ? salienteRR : actual;
            if (previo != null && previo != elegido && previo.tiempoRestante > 0 && !bloques.isEmpty()) {
                BloqueTemp ultimo = bloques.get(bloques.size() - 1);
                if (!ultimo.cpuInactiva && ultimo.etiqueta.equals(previo.proceso.getId())) {
                    ultimo.interrumpidoAlFinal = true;
                }
            }

            actual = elegido;

            if (actual == null) {
                registrarUnidadEnGantt(bloques, "IDLE", tiempo, true, false);
                tiempo++;
                continue;
            }

            if (actual.primeraEjecucion == -1) {
                actual.primeraEjecucion = tiempo;
            }
            boolean esReanudacion = idsYaIniciadosAntes.contains(actual.proceso.getId())
                    && (bloques.isEmpty() || !bloques.get(bloques.size() - 1).etiqueta.equals(actual.proceso.getId()));
            idsYaIniciadosAntes.add(actual.proceso.getId());

            // Si en RR el mismo proceso vuelve a ser elegido porque la cola estaba vacia,
            // no debe marcarse como reanudacion ni interrupcion.
            if (!bloques.isEmpty() && !bloques.get(bloques.size() - 1).cpuInactiva
                    && bloques.get(bloques.size() - 1).etiqueta.equals(actual.proceso.getId())) {
                bloques.get(bloques.size() - 1).interrumpidoAlFinal = false;
                esReanudacion = false;
            }

            registrarUnidadEnGantt(bloques, actual.proceso.getId(), tiempo, false, esReanudacion);

            // Consumir 1 unidad de CPU
            actual.tiempoRestante--;
            quantumConsumido++;
            tiempo++;

            if (actual.tiempoRestante == 0) {
                actual.finalizacion = tiempo;
                disponibles.remove(actual);
                completados++;
                actual = null;
                quantumConsumido = 0;
            } else if (algoritmo == AlgoritmoPlanificacion.ROUND_ROBIN && quantumConsumido == quantum) {
                pendienteReencolarRR = actual;
            }
        }

        // Construir segmentos finales y metricas respetando el orden original de entrada
        List<SegmentoGantt> segmentos = new ArrayList<>();
        int segmentosProceso = 0;
        int interrupciones = 0;
        for (BloqueTemp b : bloques) {
            segmentos.add(new SegmentoGantt(
                    b.etiqueta,
                    b.inicio,
                    b.fin,
                    b.cpuInactiva,
                    b.interrumpidoAlFinal,
                    b.reanudacion
            ));
            if (!b.cpuInactiva) {
                segmentosProceso++;
                if (b.interrumpidoAlFinal) {
                    interrupciones++;
                }
            }
        }

        Map<String, EstadoEjecucion> porId = new HashMap<>();
        for (EstadoEjecucion e : estados) {
            porId.put(e.proceso.getId(), e);
        }

        List<MetricasProceso> metricas = new ArrayList<>();
        double sumaRetorno = 0;
        double sumaEspera = 0;
        double sumaRespuesta = 0;

        for (ProcesoPlanificacion p : procesosEntrada) {
            EstadoEjecucion e = porId.get(p.getId());
            int retorno = e.finalizacion - p.getTiempoLlegada();
            int espera = retorno - p.getRafagaCpu();
            int respuesta = e.primeraEjecucion - p.getTiempoLlegada();

            sumaRetorno += retorno;
            sumaEspera += espera;
            sumaRespuesta += respuesta;

            metricas.add(new MetricasProceso(p, e.primeraEjecucion, e.finalizacion, retorno, espera, respuesta));
        }

        int n = procesosEntrada.size();
        int cambiosProceso = Math.max(0, segmentosProceso - 1);

        return new ResultadoPlanificacion(
                algoritmo,
                algoritmo == AlgoritmoPlanificacion.ROUND_ROBIN ? quantum : null,
                segmentos,
                metricas,
                sumaEspera / n,
                sumaRetorno / n,
                sumaRespuesta / n,
                cambiosProceso,
                interrupciones
        );
    }

    /*Ejecuta todos los algoritmos obligatorios sobre un mismo conjunto de procesos para construir la tabla comparativa (M7.5).*/
    public List<ResultadoPlanificacion> compararTodos(List<ProcesoPlanificacion> procesos, int quantum) {
        List<ResultadoPlanificacion> resultados = new ArrayList<>();
        for (AlgoritmoPlanificacion alg : AlgoritmoPlanificacion.values()) {
            Integer q = (alg == AlgoritmoPlanificacion.ROUND_ROBIN) ? quantum : null;
            resultados.add(simular(procesos, alg, q));
        }
        return resultados;
    }

    private EstadoEjecucion seleccionarProceso(
            AlgoritmoPlanificacion algoritmo,
            EstadoEjecucion actual,
            List<EstadoEjecucion> disponibles,
            Deque<EstadoEjecucion> colaRR
    ) {
        if (disponibles.isEmpty() && actual == null && colaRR.isEmpty()) {
            return null;
        }

        return switch (algoritmo) {
            case FCFS -> {
                if (actual != null) {
                    yield actual;
                }
                yield disponibles.stream()
                        .min(Comparator.comparing(e -> e.proceso, ProcesoPlanificacion.COMPARADOR_LLEGADA_E_ID))
                        .orElse(null);
            }
            case SJF -> {
                if (actual != null) {
                    yield actual;
                }
                yield disponibles.stream()
                        .min(Comparator.<EstadoEjecucion>comparingInt(e -> e.proceso.getRafagaCpu())
                                .thenComparing(e -> e.proceso, ProcesoPlanificacion.COMPARADOR_LLEGADA_E_ID))
                        .orElse(null);
            }
            case SRTF -> {
                EstadoEjecucion mejor = disponibles.stream()
                        .min(Comparator.<EstadoEjecucion>comparingInt(e -> e.tiempoRestante)
                                .thenComparing(e -> e.proceso, ProcesoPlanificacion.COMPARADOR_LLEGADA_E_ID))
                        .orElse(null);
                if (actual != null && mejor != null && actual.tiempoRestante == mejor.tiempoRestante) {
                    yield actual;
                }
                yield mejor;
            }
            case ROUND_ROBIN -> {
                if (actual != null) {
                    yield actual;
                }
                yield colaRR.pollFirst();
            }
            case PRIORIDAD_NO_EXPROPIATIVA -> {
                if (actual != null) {
                    yield actual;
                }
                yield disponibles.stream()
                        .min(Comparator.<EstadoEjecucion>comparingInt(e -> e.proceso.getPrioridad())
                                .thenComparing(e -> e.proceso, ProcesoPlanificacion.COMPARADOR_LLEGADA_E_ID))
                        .orElse(null);
            }
            case PRIORIDAD_EXPROPIATIVA -> {
                EstadoEjecucion mejor = disponibles.stream()
                        .min(Comparator.<EstadoEjecucion>comparingInt(e -> e.proceso.getPrioridad())
                                .thenComparing(e -> e.proceso, ProcesoPlanificacion.COMPARADOR_LLEGADA_E_ID))
                        .orElse(null);
                if (actual != null && mejor != null && actual.proceso.getPrioridad() == mejor.proceso.getPrioridad()) {
                    yield actual;
                }
                yield mejor;
            }
        };
    }

    private void registrarUnidadEnGantt(
            List<BloqueTemp> bloques,
            String etiqueta,
            int tiempoInicio,
            boolean cpuInactiva,
            boolean reanudacion
    ) {
        if (!bloques.isEmpty()) {
            BloqueTemp ultimo = bloques.get(bloques.size() - 1);
            if (ultimo.cpuInactiva == cpuInactiva && ultimo.etiqueta.equals(etiqueta) && ultimo.fin == tiempoInicio) {
                ultimo.fin = tiempoInicio + 1;
                return;
            }
        }
        bloques.add(new BloqueTemp(etiqueta, tiempoInicio, tiempoInicio + 1, cpuInactiva, reanudacion));
    }

    private void validarEntrada(
            List<ProcesoPlanificacion> procesos,
            AlgoritmoPlanificacion algoritmo,
            Integer quantum
    ) {
        if (procesos == null || procesos.isEmpty()) {
            throw new IllegalArgumentException("Debe existir al menos un proceso para simular.");
        }
        Set<String> ids = new HashSet<>();
        for (ProcesoPlanificacion p : procesos) {
            if (!ids.add(p.getId())) {
                throw new IllegalArgumentException("Identificador de proceso duplicado: " + p.getId());
            }
        }
        if (algoritmo == AlgoritmoPlanificacion.ROUND_ROBIN && (quantum == null || quantum <= 0)) {
            throw new IllegalArgumentException("Round Robin requiere un quantum mayor que cero.");
        }
    }

    private static final class EstadoEjecucion {
        private final ProcesoPlanificacion proceso;
        private int tiempoRestante;
        private int primeraEjecucion = -1;
        private int finalizacion = -1;

        private EstadoEjecucion(ProcesoPlanificacion proceso) {
            this.proceso = proceso;
            this.tiempoRestante = proceso.getRafagaCpu();
        }
    }

    private static final class BloqueTemp {
        private final String etiqueta;
        private final int inicio;
        private int fin;
        private final boolean cpuInactiva;
        private boolean interrumpidoAlFinal;
        private final boolean reanudacion;

        private BloqueTemp(String etiqueta, int inicio, int fin, boolean cpuInactiva, boolean reanudacion) {
            this.etiqueta = etiqueta;
            this.inicio = inicio;
            this.fin = fin;
            this.cpuInactiva = cpuInactiva;
            this.reanudacion = reanudacion;
        }
    }
}
