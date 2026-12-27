package com.printlab.app.observer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Evento client-side che descrive una modifica apportata a una bobina di filamento
 * (in particolare su {@code peso_residuo} o {@code soglia_allarme}).
 */
public class FilamentoEvent {

    public enum TipoModifica {
        PESO_RESIDUO,
        SOGLIA_ALLARME
    }

    private final Long idFilamento;
    private final String nomeFilamento;
    private final TipoModifica tipoModifica;
    private final String campoModificato;
    private final Object valoreVecchio;
    private final Object valoreNuovo;
    private final LocalDateTime timestamp;

    public FilamentoEvent(Long idFilamento,
                          String nomeFilamento,
                          TipoModifica tipoModifica,
                          String campoModificato,
                          Object valoreVecchio,
                          Object valoreNuovo) {
        this.idFilamento = Objects.requireNonNull(idFilamento, "idFilamento non puo' essere null");
        this.nomeFilamento = nomeFilamento;
        this.tipoModifica = Objects.requireNonNull(tipoModifica, "tipoModifica non puo' essere null");
        this.campoModificato = Objects.requireNonNull(campoModificato, "campoModificato non puo' essere null");
        this.valoreVecchio = valoreVecchio;
        this.valoreNuovo = valoreNuovo;
        this.timestamp = LocalDateTime.now();
    }

    public Long getIdFilamento() {
        return idFilamento;
    }

    public String getNomeFilamento() {
        return nomeFilamento;
    }

    public TipoModifica getTipoModifica() {
        return tipoModifica;
    }

    public String getCampoModificato() {
        return campoModificato;
    }

    public Object getValoreVecchio() {
        return valoreVecchio;
    }

    public Object getValoreNuovo() {
        return valoreNuovo;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public BigDecimal getValoreVecchioBigDecimal() {
        if (valoreVecchio instanceof BigDecimal bd) {
            return bd;
        }
        if (valoreVecchio != null) {
            return new BigDecimal(valoreVecchio.toString());
        }
        return null;
    }

    public BigDecimal getValoreNuovoBigDecimal() {
        if (valoreNuovo instanceof BigDecimal bd) {
            return bd;
        }
        if (valoreNuovo != null) {
            return new BigDecimal(valoreNuovo.toString());
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FilamentoEvent that = (FilamentoEvent) o;
        return Objects.equals(idFilamento, that.idFilamento)
                && tipoModifica == that.tipoModifica
                && Objects.equals(campoModificato, that.campoModificato)
                && Objects.equals(valoreVecchio, that.valoreVecchio)
                && Objects.equals(valoreNuovo, that.valoreNuovo)
                && Objects.equals(timestamp, that.timestamp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idFilamento, tipoModifica, campoModificato, valoreVecchio, valoreNuovo, timestamp);
    }

    @Override
    public String toString() {
        return "FilamentoEvent{"
                + "idFilamento=" + idFilamento
                + ", nomeFilamento='" + nomeFilamento + '\''
                + ", tipoModifica=" + tipoModifica
                + ", campoModificato='" + campoModificato + '\''
                + ", valoreVecchio=" + valoreVecchio
                + ", valoreNuovo=" + valoreNuovo
                + ", timestamp=" + timestamp
                + '}';
    }
}
