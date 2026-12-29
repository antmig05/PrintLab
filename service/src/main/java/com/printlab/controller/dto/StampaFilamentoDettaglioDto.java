package com.printlab.controller.dto;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * DTO di risposta per gli endpoint {@code GET /stampe/{id}/filamenti} e
 * {@code GET /stampe/filamenti}. Rappresenta una bobina di filamento utilizzata
 * da una stampa 3D, con il peso consumato da quella bobina nella stampa.
 * <p>
 * Classe Java puro senza Lombok: costruttore vuoto + completo, getter/setter,
 * {@code equals()}/{@code hashCode()}/{@code toString()} scritti a mano.
 */
public class StampaFilamentoDettaglioDto {

    private Long idFilamento;
    private String nomeFilamento;
    private String materiale;
    private BigDecimal pesoConsumato;

    public StampaFilamentoDettaglioDto() {
    }

    public StampaFilamentoDettaglioDto(Long idFilamento, String nomeFilamento,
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StampaFilamentoDettaglioDto that = (StampaFilamentoDettaglioDto) o;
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
        return "StampaFilamentoDettaglioDto{"
                + "idFilamento=" + idFilamento
                + ", nomeFilamento='" + nomeFilamento + '\''
                + ", materiale='" + materiale + '\''
                + ", pesoConsumato=" + pesoConsumato
                + '}';
    }
}
