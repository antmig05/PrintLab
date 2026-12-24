package com.printlab.controller.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO di richiesta per l'endpoint {@code POST /api/diagnosis} (Task 7.7 - Fase 7).
 * <p>
 * Espone i campi JSON come descritti in {@code API.md}, usando {@code snake_case}
 * per i nomi dei campi ({@code id_stampa}, {@code problema_comune}).
 * <p>
 * Viene convertito in {@link com.printlab.llm.dto.DiagnosisRequest} prima di essere
 * passato al {@link com.printlab.llm.LlmDiagnosisService}.
 */
public class DiagnosisApiRequest {

    @JsonProperty("id_stampa")
    private Long stampaId;

    @JsonProperty("problema_comune")
    private String problemaComune;

    public DiagnosisApiRequest() {
    }

    public DiagnosisApiRequest(Long stampaId, String problemaComune) {
        this.stampaId = stampaId;
        this.problemaComune = problemaComune;
    }

    public Long getStampaId() {
        return stampaId;
    }

    public void setStampaId(Long stampaId) {
        this.stampaId = stampaId;
    }

    public String getProblemaComune() {
        return problemaComune;
    }

    public void setProblemaComune(String problemaComune) {
        this.problemaComune = problemaComune;
    }
}
