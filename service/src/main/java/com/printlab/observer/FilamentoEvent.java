package com.printlab.observer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Evento che descrive una modifica apportata a una bobina di filamento
 * (in particolare su {@code peso_residuo} o {@code soglia_allarme}).
 * <p>
 * Viene pubblicato da {@link ObservationManager} verso tutti gli osservatori
 * registrati (controller UI S1, S2, S3) per consentire l'aggiornamento degli
 * indicatori visivi previsti da RB-4, RF-12 e RF-13:
 * <ul>
 *   <li>ROSSO se {@code peso_residuo < soglia_allarme}</li>
 *   <li>GIALLO se {@code peso_residuo < 30% * peso_originale}</li>
 *   <li>VERDE altrimenti</li>
 * </ul>
 *
 * @see FilamentoObserver
 * @see ObservationManager
 */
public class FilamentoEvent {

    /** Tipo di modifica rilevata sulla bobina. */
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

    /**
     * Costruisce un evento di modifica filamento.
     *
     * @param idFilamento     id della bobina modificata (non {@code null})
     * @param nomeFilamento   nome della bobina (pu&ograve; essere {@code null})
     * @param tipoModifica    tipo di modifica (non {@code null})
     * @param campoModificato nome del campo modificato (es. {@code peso_residuo}, non {@code null})
     * @param valoreVecchio   valore precedente del campo (pu&ograve; essere {@code null})
     * @param valoreNuovo     nuovo valore del campo (pu&ograve; essere {@code null})
     */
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

    /**
     * Restituisce il nome del campo modificato (es. {@code peso_residuo}).
     *
     * @return campo modificato (mai {@code null})
     */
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

    /**
     * Restituisce il vecchio valore castato a {@link BigDecimal}, se numerico.
     *
     * @return vecchio valore come BigDecimal, o {@code null} se assente/non numerico
     */
    public BigDecimal getValoreVecchioBigDecimal() {
        if (valoreVecchio instanceof BigDecimal bd) {
            return bd;
        }
        if (valoreVecchio != null) {
            return new BigDecimal(valoreVecchio.toString());
        }
        return null;
    }

    /**
     * Restituisce il nuovo valore castato a {@link BigDecimal}, se numerico.
     *
     * @return nuovo valore come BigDecimal, o {@code null} se assente/non numerico
     */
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
