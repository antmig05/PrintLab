package com.printlab.model;

import com.printlab.model.enums.Materiale;
import com.printlab.model.listener.FilamentoListener;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entit&agrave; JPA che rappresenta una bobina di filamento.
 * <p>
 * Campi coerenti con {@code MODELLO_DATI.md} sezione 2.1 e vincoli di integrit&agrave;
 * {@code peso_residuo <= peso_originale}, {@code peso_consumato_totale = peso_originale - peso_residuo},
 * {@code percentuale_utilizzo = (peso_consumato_totale / peso_originale) * 100}.
 * <p>
 * Soddisfa i requisiti funzionali RF-1, RF-2, RF-8, RF-9, RF-12, RF-13 e supporta
 * le regole di business RB-1, RB-4, RB-6 tramite i campi di supporto.
 *
 * @see FilamentoListener listener per {@code ultima_modifica} e calcolo campi derivati
 */
@Entity
@Table(
        name = "filamenti",
        uniqueConstraints = @UniqueConstraint(columnNames = "nome")
)
@EntityListeners(FilamentoListener.class)
public class Filamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotBlank(message = "Il nome della bobina è obbligatorio")
    @Size(max = 100, message = "Il nome non può superare i 100 caratteri")
    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @NotBlank(message = "La marca è obbligatoria")
    @Size(max = 50, message = "La marca non può superare i 50 caratteri")
    @Column(name = "marca", nullable = false, length = 50)
    private String marca;

    @NotBlank(message = "Il colore è obbligatorio")
    @Size(max = 30, message = "Il colore non può superare i 30 caratteri")
    @Column(name = "colore", nullable = false, length = 30)
    private String colore;

    @NotNull(message = "Il materiale è obbligatorio")
    @Enumerated(EnumType.STRING)
    @Column(name = "materiale", nullable = false, length = 20)
    private Materiale materiale;

    @NotNull(message = "Il peso originale è obbligatorio")
    @DecimalMin(value = "0.01", inclusive = false, message = "Il peso originale deve essere maggiore di 0")
    @Column(name = "peso_originale", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoOriginale;

    @NotNull(message = "Il peso residuo è obbligatorio")
    @DecimalMin(value = "0", inclusive = true, message = "Il peso residuo non può essere negativo")
    @Column(name = "peso_residuo", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoResiduo;

    @NotNull(message = "Il peso consumato totale è obbligatorio")
    @DecimalMin(value = "0", inclusive = true, message = "Il peso consumato totale non può essere negativo")
    @DecimalMax(value = "1000000", inclusive = true, message = "Il peso consumato totale è fuori range")
    @Column(name = "peso_consumato_totale", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoConsumatoTotale;

    @NotNull(message = "La percentuale di utilizzo è obbligatoria")
    @DecimalMin(value = "0", inclusive = true, message = "La percentuale di utilizzo non può essere negativa")
    @DecimalMax(value = "100", inclusive = true, message = "La percentuale di utilizzo non può superare il 100%")
    @Column(name = "percentuale_utilizzo", nullable = false, precision = 5, scale = 2)
    private BigDecimal percentualeUtilizzo;

    @NotNull(message = "La soglia di allarme è obbligatoria")
    @DecimalMin(value = "0", inclusive = true, message = "La soglia di allarme non può essere negativa")
    @Column(name = "soglia_allarme", nullable = false, precision = 10, scale = 2)
    private BigDecimal sogliaAllarme;

    @NotNull
    @Column(name = "data_creazione", nullable = false, updatable = false)
    private LocalDateTime dataCreazione;

    @NotNull
    @Column(name = "ultima_modifica", nullable = false)
    private LocalDateTime ultimaModifica;

    public Filamento() {
    }

    public Filamento(Long id, String nome, String marca, String colore, Materiale materiale,
                     BigDecimal pesoOriginale, BigDecimal pesoResiduo,
                     BigDecimal pesoConsumatoTotale, BigDecimal percentualeUtilizzo,
                     BigDecimal sogliaAllarme, LocalDateTime dataCreazione,
                     LocalDateTime ultimaModifica) {
        this.id = id;
        this.nome = nome;
        this.marca = marca;
        this.colore = colore;
        this.materiale = materiale;
        this.pesoOriginale = pesoOriginale;
        this.pesoResiduo = pesoResiduo;
        this.pesoConsumatoTotale = pesoConsumatoTotale;
        this.percentualeUtilizzo = percentualeUtilizzo;
        this.sogliaAllarme = sogliaAllarme;
        this.dataCreazione = dataCreazione;
        this.ultimaModifica = ultimaModifica;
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

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getColore() {
        return colore;
    }

    public void setColore(String colore) {
        this.colore = colore;
    }

    public Materiale getMateriale() {
        return materiale;
    }

    public void setMateriale(Materiale materiale) {
        this.materiale = materiale;
    }

    public BigDecimal getPesoOriginale() {
        return pesoOriginale;
    }

    public void setPesoOriginale(BigDecimal pesoOriginale) {
        this.pesoOriginale = pesoOriginale;
    }

    public BigDecimal getPesoResiduo() {
        return pesoResiduo;
    }

    public void setPesoResiduo(BigDecimal pesoResiduo) {
        this.pesoResiduo = pesoResiduo;
    }

    public BigDecimal getPesoConsumatoTotale() {
        return pesoConsumatoTotale;
    }

    public void setPesoConsumatoTotale(BigDecimal pesoConsumatoTotale) {
        this.pesoConsumatoTotale = pesoConsumatoTotale;
    }

    public BigDecimal getPercentualeUtilizzo() {
        return percentualeUtilizzo;
    }

    public void setPercentualeUtilizzo(BigDecimal percentualeUtilizzo) {
        this.percentualeUtilizzo = percentualeUtilizzo;
    }

    public BigDecimal getSogliaAllarme() {
        return sogliaAllarme;
    }

    public void setSogliaAllarme(BigDecimal sogliaAllarme) {
        this.sogliaAllarme = sogliaAllarme;
    }

    public LocalDateTime getDataCreazione() {
        return dataCreazione;
    }

    public void setDataCreazione(LocalDateTime dataCreazione) {
        this.dataCreazione = dataCreazione;
    }

    public LocalDateTime getUltimaModifica() {
        return ultimaModifica;
    }

    public void setUltimaModifica(LocalDateTime ultimaModifica) {
        this.ultimaModifica = ultimaModifica;
    }

    /**
     * Restituisce {@code true} se il residuo &egrave; sotto la soglia di allarme (RB-4).
     * Campo calcolato, non persistito.
     */
    @Transient
    public boolean isSottoSogliaAllarme() {
        if (pesoResiduo == null || sogliaAllarme == null) {
            return false;
        }
        return pesoResiduo.compareTo(sogliaAllarme) < 0;
    }

    /**
     * Restituisce {@code true} se il residuo &egrave; inferiore al 30% del peso originale
     * (indicatore giallo per RF-13).
     * Campo calcolato, non persistito.
     */
    @Transient
    public boolean isSottoTrentaPercento() {
        if (pesoResiduo == null || pesoOriginale == null
                || pesoOriginale.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal trentaPercento = pesoOriginale.multiply(new BigDecimal("0.30"));
        return pesoResiduo.compareTo(trentaPercento) < 0;
    }

    /**
     * Restituisce lo stato dell'indicatore visivo della bobina:
     * <ul>
     *   <li>ROSSO se {@code peso_residuo < soglia_allarme}</li>
     *   <li>GIALLO se {@code peso_residuo < 30% * peso_originale}</li>
     *   <li>VERDE altrimenti</li>
     * </ul>
     * Coerente con RF-12, RF-13 e RB-4.
     */
    @Transient
    public String getStatoIndicatore() {
        if (isSottoSogliaAllarme()) {
            return "ROSSO";
        }
        if (isSottoTrentaPercento()) {
            return "GIALLO";
        }
        return "VERDE";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Filamento that = (Filamento) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Filamento{"
                + "id=" + id
                + ", nome='" + nome + '\''
                + ", marca='" + marca + '\''
                + ", colore='" + colore + '\''
                + ", materiale=" + materiale
                + ", pesoOriginale=" + pesoOriginale
                + ", pesoResiduo=" + pesoResiduo
                + ", pesoConsumatoTotale=" + pesoConsumatoTotale
                + ", percentualeUtilizzo=" + percentualeUtilizzo
                + ", sogliaAllarme=" + sogliaAllarme
                + ", dataCreazione=" + dataCreazione
                + ", ultimaModifica=" + ultimaModifica
                + '}';
    }
}
