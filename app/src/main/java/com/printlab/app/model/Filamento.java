package com.printlab.app.model;

import com.printlab.app.model.enums.Materiale;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * DTO client-side che rappresenta una bobina di filamento scambiata via JSON
 * con il servizio REST Spring Boot.
 */
public class Filamento {

    private Long id;
    private String nome;
    private String marca;
    private String colore;
    private Materiale materiale;
    private BigDecimal pesoOriginale;
    private BigDecimal pesoResiduo;
    private BigDecimal pesoConsumatoTotale;
    private BigDecimal percentualeUtilizzo;
    private BigDecimal sogliaAllarme;
    private LocalDateTime dataCreazione;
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
     */
    public boolean isSottoSogliaAllarme() {
        if (pesoResiduo == null || sogliaAllarme == null) {
            return false;
        }
        return pesoResiduo.compareTo(sogliaAllarme) < 0;
    }

    /**
     * Restituisce {@code true} se il residuo &egrave; inferiore al 30% del peso originale (RF-13).
     */
    public boolean isSottoTrentaPercento() {
        if (pesoResiduo == null || pesoOriginale == null
                || pesoOriginale.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal trentaPercento = pesoOriginale.multiply(new BigDecimal("0.30"));
        return pesoResiduo.compareTo(trentaPercento) < 0;
    }

    /**
     * Restituisce lo stato dell'indicatore visivo della bobina (ROSSO / GIALLO / VERDE).
     */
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
