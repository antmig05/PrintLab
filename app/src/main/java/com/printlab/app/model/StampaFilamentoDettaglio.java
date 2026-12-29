package com.printlab.app.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * DTO client-side che rappresenta una bobina di filamento utilizzata da una
 * stampa 3D, scambiata via JSON con il servizio REST Spring Boot.
 * <p>
 * Classe Java puro senza Lombok: costruttori, getter/setter e helper
 * {@link #formattaRiepilogo()}.
 */
public class StampaFilamentoDettaglio {

    private Long idFilamento;
    private String nomeFilamento;
    private String materiale;
    private BigDecimal pesoConsumato;

    public StampaFilamentoDettaglio() {
    }

    public StampaFilamentoDettaglio(Long idFilamento, String nomeFilamento,
                                    String materiale, BigDecimal pesoConsumato) {
        this.idFilamento = idFilamento;
        this.nomeFilamento = nomeFilamento;
        this.materiale = materiale;
        this.pesoConsumato = pesoConsumato;
    }

    public Long getIdFilamento() {
        return idFilamento;
    }

    public void setIdFilamento(Long idFilamento) {
        this.idFilamento = idFilamento;
    }

    public String getNomeFilamento() {
        return nomeFilamento;
    }

    public void setNomeFilamento(String nomeFilamento) {
        this.nomeFilamento = nomeFilamento;
    }

    public String getMateriale() {
        return materiale;
    }

    public void setMateriale(String materiale) {
        this.materiale = materiale;
    }

    public BigDecimal getPesoConsumato() {
        return pesoConsumato;
    }

    public void setPesoConsumato(BigDecimal pesoConsumato) {
        this.pesoConsumato = pesoConsumato;
    }

    /**
     * Restituisce una stringa di riepilogo della bobina nel formato
     * {@code "NomeFilamento (pesoConsumato g)"}, ad esempio
     * {@code "PLA Bianco (100g)"}. Il peso è formattato con
     * {@link BigDecimal#stripTrailingZeros()} per evitare zeri non significativi.
     * Restituisce {@code "-"} se il nome manca.
     */
    public String formattaRiepilogo() {
        if (nomeFilamento == null || nomeFilamento.isBlank()) {
            return "-";
        }
        if (pesoConsumato != null) {
            return nomeFilamento + " ("
                    + pesoConsumato.stripTrailingZeros().toPlainString() + "g)";
        }
        return nomeFilamento;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StampaFilamentoDettaglio that = (StampaFilamentoDettaglio) o;
        return Objects.equals(idFilamento, that.idFilamento)
                && Objects.equals(nomeFilamento, that.nomeFilamento)
                && Objects.equals(materiale, that.materiale)
                && Objects.equals(pesoConsumato, that.pesoConsumato);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idFilamento, nomeFilamento, materiale, pesoConsumato);
    }

    @Override
    public String toString() {
        return "StampaFilamentoDettaglio{"
                + "idFilamento=" + idFilamento
                + ", nomeFilamento='" + nomeFilamento + '\''
                + ", materiale='" + materiale + '\''
                + ", pesoConsumato=" + pesoConsumato
                + '}';
    }
}
