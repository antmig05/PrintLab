package com.printlab.model;

import com.printlab.model.enums.EsitoStampa;
import com.printlab.model.enums.ProblemaComune;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entit&agrave; JPA che rappresenta una stampa 3D effettuata.
 * <p>
 * Campi coerenti con {@code MODELLO_DATI.md} sezione 2.2.
 * Soddisfa i requisiti funzionali RF-3, RF-4, RF-5, RF-6, RF-10, RF-14 e supporta
 * le regole di business RB-1, RB-2, RB-3 tramite le associazioni a {@link StampaFilamento}
 * (relazione gestita in {@code com.printlab.model.StampaFilamento}, task 2.3).
 * <p>
 * Il campo {@code llm_diagnosis_json} memorizza la risposta strutturata del LLM
 * (endpoint {@code POST /api/diagnosis}, RF-5/RF-6).
 *
 * @see ProblemaComune (8 valori RF-14, usato per il menu a tendina diagnosi AI)
 * @see EsitoStampa (9 valori, esito principale della stampa)
 */
@Entity
@Table(name = "stampe_3d")
public class Stampa3D {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotBlank(message = "Il nome della stampa è obbligatorio")
    @Size(max = 100, message = "Il nome non può superare i 100 caratteri")
    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @NotNull(message = "L'esito di stampa è obbligatorio")
    @Enumerated(EnumType.STRING)
    @Column(name = "esito", nullable = false, length = 40)
    private EsitoStampa esito;

    @Size(max = 2000, message = "La descrizione non può superare i 2000 caratteri")
    @Column(name = "descrizione", length = 2000)
    private String descrizione;

    @NotNull
    @Column(name = "data_creazione", nullable = false, updatable = false)
    private LocalDateTime dataCreazione;

    @Enumerated(EnumType.STRING)
    @Column(name = "problema_comune", length = 40)
    private ProblemaComune problemaComune;

    /**
     * Oggetto JSON strutturato ricevuto dal LLM al termine della diagnosi.
     * Mappato su {@code TEXT} per essere compatibile sia con MySQL 8 sia con H2
     * (i test di Fase 10 eseguono su H2 in memoria senza MySQL).
     */
    @Column(name = "llm_diagnosis_json", columnDefinition = "TEXT")
    private String llmDiagnosisJson;

    @NotNull(message = "Il consumo totale di filamento è obbligatorio")
    @DecimalMin(value = "0", inclusive = true, message = "Il consumo totale non può essere negativo")
    @Column(name = "consumo_totale_filamento", nullable = false, precision = 10, scale = 2)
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

    /**
     * Eseguito prima di ogni INSERT: imposta {@code data_creazione}.
     */
    @PrePersist
    void onPrePersist() {
        if (dataCreazione == null) {
            dataCreazione = java.time.LocalDateTime.now();
        }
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
