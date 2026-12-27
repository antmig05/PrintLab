package com.printlab.app.model;

import com.printlab.app.model.enums.EsitoStampa;
import com.printlab.app.model.enums.ProblemaComune;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * DTO client-side che rappresenta una stampa 3D scambiata via JSON
 * con il servizio REST Spring Boot.
 */
public class Stampa3D {

    private Long id;
    private String nome;
    private EsitoStampa esito;
    private String descrizione;
    private LocalDateTime dataCreazione;
    private ProblemaComune problemaComune;
    private String llmDiagnosisJson;
    private BigDecimal consumoTotaleFilamento;

    public Stampa3D() {
    }

    public Stampa3D(Long id, String nome, EsitoStampa esito, String descrizione,
                    LocalDateTime dataCreazione, ProblemaComune problemaComune,
                    String llmDiagnosisJson, BigDecimal consumoTotaleFilamento) {
        this.id = id;
        this.nome = nome;
        this.esito = esito;
        this.descrizione = descrizione;
        this.dataCreazione = dataCreazione;
        this.problemaComune = problemaComune;
        this.llmDiagnosisJson = llmDiagnosisJson;
        this.consumoTotaleFilamento = consumoTotaleFilamento;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public EsitoStampa getEsito() {
        return esito;
    }

    public void setEsito(EsitoStampa esito) {
        this.esito = esito;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public void setDescrizione(String descrizione) {
        this.descrizione = descrizione;
    }

    public LocalDateTime getDataCreazione() {
        return dataCreazione;
    }

    public void setDataCreazione(LocalDateTime dataCreazione) {
        this.dataCreazione = dataCreazione;
    }

    public ProblemaComune getProblemaComune() {
        return problemaComune;
    }

    public void setProblemaComune(ProblemaComune problemaComune) {
        this.problemaComune = problemaComune;
    }

    public String getLlmDiagnosisJson() {
        return llmDiagnosisJson;
    }

    public void setLlmDiagnosisJson(String llmDiagnosisJson) {
        this.llmDiagnosisJson = llmDiagnosisJson;
    }

    public BigDecimal getConsumoTotaleFilamento() {
        return consumoTotaleFilamento;
    }

    public void setConsumoTotaleFilamento(BigDecimal consumoTotaleFilamento) {
        this.consumoTotaleFilamento = consumoTotaleFilamento;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Stampa3D that = (Stampa3D) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Stampa3D{"
                + "id=" + id
                + ", nome='" + nome + '\''
                + ", esito=" + esito
                + ", descrizione='" + descrizione + '\''
                + ", dataCreazione=" + dataCreazione
                + ", problemaComune=" + problemaComune
                + ", llmDiagnosisJson='" + llmDiagnosisJson + '\''
                + ", consumoTotaleFilamento=" + consumoTotaleFilamento
                + '}';
    }
}
