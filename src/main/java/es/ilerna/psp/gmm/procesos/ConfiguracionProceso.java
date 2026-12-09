package es.ilerna.psp.gmm.procesos;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/*Configuracion parametrizada para lanzar un subproceso a traves del componente reutilizable {@link EjecutorProcesos}.*/
public final class ConfiguracionProceso {

    private final List<String> comando;
    private final Path directorioTrabajo;
    private final Long timeoutSegundos;
    private final boolean combinarFlujos;
    private final boolean heredarConsola;
    private final Path ficheroSalida;
    private final boolean anexarSalida;
    private final Path ficheroError;
    private final boolean mostrarTrazasCicloVida;

    private ConfiguracionProceso(Builder builder) {
        this.comando = Collections.unmodifiableList(new ArrayList<>(builder.comando));
        this.directorioTrabajo = builder.directorioTrabajo;
        this.timeoutSegundos = builder.timeoutSegundos;
        this.combinarFlujos = builder.combinarFlujos;
        this.heredarConsola = builder.heredarConsola;
        this.ficheroSalida = builder.ficheroSalida;
        this.anexarSalida = builder.anexarSalida;
        this.ficheroError = builder.ficheroError;
        this.mostrarTrazasCicloVida = builder.mostrarTrazasCicloVida;
    }

    public List<String> getComando() {
        return comando;
    }

    public Path getDirectorioTrabajo() {
        return directorioTrabajo;
    }

    public Long getTimeoutSegundos() {
        return timeoutSegundos;
    }

    public boolean isCombinarFlujos() {
        return combinarFlujos;
    }

    public boolean isHeredarConsola() {
        return heredarConsola;
    }

    public Path getFicheroSalida() {
        return ficheroSalida;
    }

    public boolean isAnexarSalida() {
        return anexarSalida;
    }

    public Path getFicheroError() {
        return ficheroError;
    }

    public boolean isMostrarTrazasCicloVida() {
        return mostrarTrazasCicloVida;
    }

    public static Builder builder(List<String> comando) {
        return new Builder(comando);
    }

    /*Patron Builder para construir configuraciones de proceso de forma legible.*/
    public static final class Builder {
        private final List<String> comando;
        private Path directorioTrabajo;
        private Long timeoutSegundos;
        private boolean combinarFlujos;
        private boolean heredarConsola;
        private Path ficheroSalida;
        private boolean anexarSalida;
        private Path ficheroError;
        private boolean mostrarTrazasCicloVida;

        private Builder(List<String> comando) {
            if (comando == null || comando.isEmpty()) {
                throw new IllegalArgumentException("El comando no puede ser nulo ni vacio.");
            }
            this.comando = comando;
        }

        public Builder directorioTrabajo(Path directorioTrabajo) {
            this.directorioTrabajo = directorioTrabajo;
            return this;
        }

        public Builder timeoutSegundos(Long timeoutSegundos) {
            this.timeoutSegundos = timeoutSegundos;
            return this;
        }

        public Builder combinarFlujos(boolean combinarFlujos) {
            this.combinarFlujos = combinarFlujos;
            return this;
        }

        public Builder heredarConsola(boolean heredarConsola) {
            this.heredarConsola = heredarConsola;
            return this;
        }

        public Builder ficheroSalida(Path ficheroSalida, boolean anexar) {
            this.ficheroSalida = ficheroSalida;
            this.anexarSalida = anexar;
            return this;
        }

        public Builder ficheroError(Path ficheroError) {
            this.ficheroError = ficheroError;
            return this;
        }

        public Builder mostrarTrazasCicloVida(boolean mostrar) {
            this.mostrarTrazasCicloVida = mostrar;
            return this;
        }

        public ConfiguracionProceso build() {
            return new ConfiguracionProceso(this);
        }
    }
}
