package com.printlab.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entit&agrave; JPA di associazione tra {@link Stampa3D} e {@link Filamento} (molti-a-molti).
 * <p>
 * Cattura quale bobina &egrave; stata usata per una stampa e quanti grammi sono stati
 * consumati da ciascuna bobina. Permette a una stampa di utilizzare pi&ugrave; bobine
 * contemporaneamente (RF-3) e a una bobina di essere usata in pi&ugrave; stampe.
 * <p>
 * Campi coerenti con {@code MODELLO_DATI.md} sezione 2.3.
 * Soddisfa RF-3 e fornisce i dati di base per le regole di business RB-1, RB-2, RB-3,
 * RB-5 e RB-6 (calcoli eseguiti a livello di servizio/catena di validazione).
 *
 * @see Filamento
 * @see Stampa3D
 */
@Entity
@Table(
        name = "stampe_filamento",
        uniqueConstraints = @UniqueConstraint( // Una bobina può essere registrata una sola volta per una data stampa (non posso quando registro una stampa duplicare la stessa bobina)
                name = "uk_stampa_filatura",
                columnNames = {"id_stampa", "id_filamento"}
        ),
        indexes = {
                @Index(name = "idx_stampa", columnList = "id_stampa"),
                @Index(name = "idx_filamento", columnList = "id_filamento"),
                @Index(name = "idx_stampa_filatura", columnList = "id_stampa, id_filamento")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StampaFilamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull(message = "Il riferimento alla stampa è obbligatorio")
    @Column(name = "id_stampa", nullable = false)
    private Long idStampa;

    @NotNull(message = "Il riferimento al filamento è obbligatorio")
    @Column(name = "id_filamento", nullable = false)
    private Long idFilamento;

    @NotNull(message = "Il peso consumato è obbligatorio")
    @DecimalMin(value = "0.01", inclusive = false, message = "Il peso consumato deve essere maggiore di 0")
    @Column(name = "peso_consumato", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoConsumato;

    @NotNull
    @Column(name = "data_assegnazione", nullable = false, updatable = false)
    private LocalDateTime dataAssegnazione;

    // ----------------------------------------------------------------------
    // Relazioni JPA (non mappate come colonne, usate per query/navigazione)
    // ----------------------------------------------------------------------

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_stampa", referencedColumnName = "id", insertable = false, updatable = false)
    private Stampa3D stampa;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_filamento", referencedColumnName = "id", insertable = false, updatable = false)
    private Filamento filamento;

    /**
     * Eseguito prima di ogni INSERT: imposta {@code data_assegnazione}.
     */
    @PrePersist
    void onPrePersist() {
        if (dataAssegnazione == null) {
            dataAssegnazione = java.time.LocalDateTime.now();
        }
    }
}
