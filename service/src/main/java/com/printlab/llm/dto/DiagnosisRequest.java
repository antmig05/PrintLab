package com.printlab.llm.dto;

import jakarta.validation.constraints.NotNull;

/**
 * DTO di input per la richiesta di diagnosi LLM su una stampa 3D.
 * <p>
 * Viene passato dal controller al service per invocare il ciclo Reflection
 * (Generatore &rarr; Validatore &rarr; Revisione) dell'endpoint
 * {@code POST /api/diagnosis} (RF-5, RF-6, RF-14).
 *
 * @see com.printlab.llm.LlmDiagnosisService
 */
public class DiagnosisRequest {

    /** ID della stampa da diagnosticare (obbligatorio). */
    @NotNull(message = "L'id della stampa è obbligatorio")
    private Long stampaId;

    /** Problema comune selezionato dall'utente (obbligatorio, uno degli 8 valori RF-14). */
    @NotNull(message = "Il problema comune è obbligatorio")
    private String problemaComune;

    public DiagnosisRequest() {
    }

    public DiagnosisRequest(Long stampaId, String problemaComune) {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        DiagnosisRequest that = (DiagnosisRequest) o;
        return java.util.Objects.equals(stampaId, that.stampaId)
                && java.util.Objects.equals(problemaComune, that.problemaComune);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(stampaId, problemaComune);
    }

    @Override
    public String toString() {
        return "DiagnosisRequest{"
                + "stampaId=" + stampaId
                + ", problemaComune='" + problemaComune + '\''
                + '}';
    }
}
