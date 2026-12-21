package com.printlab.model;

import com.printlab.model.enums.EsitoStampa;
import com.printlab.model.enums.ProblemaComune;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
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
     * Mappato sul tipo nativo {@code JSON} di MySQL 8.
     */
    @Column(name = "llm_diagnosis_json", columnDefinition = "JSON")
    private String llmDiagnosisJson;

    @NotNull(message = "Il consumo totale di filamento è obbligatorio")
    @DecimalMin(value = "0", inclusive = true, message = "Il consumo totale non può essere negativo")
    @Column(name = "consumo_totale_filamento", nullable = false, precision = 10, scale = 2)
    private BigDecimal consumoTotaleFilamento;

    /**
     * Eseguito prima di ogni INSERT: imposta {@code data_creazione}.
     */
    @PrePersist
    void onPrePersist() {
        if (dataCreazione == null) {
            dataCreazione = java.time.LocalDateTime.now();
        }
    }
}
