package com.printlab.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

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
        uniqueConstraints = @UniqueConstraint(
                name = "uk_stampa_filatura",
                columnNames = {"id_stampa", "id_filamento"}
        ),
        indexes = {
                @Index(name = "idx_stampa", columnList = "id_stampa"),
                @Index(name = "idx_filamento", columnList = "id_filamento"),
                @Index(name = "idx_stampa_filatura", columnList = "id_stampa, id_filamento")
        }
)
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

    public StampaFilamento() {
    }

    public StampaFilamento(Long id, Long idStampa, Long idFilamento,
                           BigDecimal pesoConsumato, LocalDateTime dataAssegnazione) {
        this.id = id;
        this.idStampa = idStampa;
        this.idFilamento = idFilamento;
        this.pesoConsumato = pesoConsumato;
        this.dataAssegnazione = dataAssegnazione;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdStampa() {
        return idStampa;
    }

    public void setIdStampa(Long idStampa) {
        this.idStampa = idStampa;
    }

    public Long getIdFilamento() {
        return idFilamento;
    }

    public void setIdFilamento(Long idFilamento) {
        this.idFilamento = idFilamento;
    }

    public BigDecimal getPesoConsumato() {
        return pesoConsumato;
    }

    public void setPesoConsumato(BigDecimal pesoConsumato) {
        this.pesoConsumato = pesoConsumato;
    }

    public LocalDateTime getDataAssegnazione() {
        return dataAssegnazione;
    }

    public void setDataAssegnazione(LocalDateTime dataAssegnazione) {
        this.dataAssegnazione = dataAssegnazione;
    }

    public Stampa3D getStampa() {
        return stampa;
    }

    public void setStampa(Stampa3D stampa) {
        this.stampa = stampa;
    }

    public Filamento getFilamento() {
        return filamento;
    }

    public void setFilamento(Filamento filamento) {
        this.filamento = filamento;
    }

    /**
     * Eseguito prima di ogni INSERT: imposta {@code data_assegnazione}.
     */
    @PrePersist
    void onPrePersist() {
        if (dataAssegnazione == null) {
            dataAssegnazione = java.time.LocalDateTime.now();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StampaFilamento that = (StampaFilamento) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "StampaFilamento{"
                + "id=" + id
                + ", idStampa=" + idStampa
                + ", idFilamento=" + idFilamento
                + ", pesoConsumato=" + pesoConsumato
                + ", dataAssegnazione=" + dataAssegnazione
                + '}';
    }
}
