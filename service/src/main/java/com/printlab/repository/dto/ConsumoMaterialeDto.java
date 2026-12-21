package com.printlab.repository.dto;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * DTO di proiezione per le statistiche di consumo per materiale (RB-5).
 * Popolato dai risultati della query di aggregazione di
 * {@link com.printlab.repository.FilamentoRepository}.
 *
 * @see com.printlab.repository.FilamentoRepository#consumoPerMaterialeRaw()
 */
public class ConsumoMaterialeDto {

    private String materiale;
    private BigDecimal consumoTotale;
    private BigDecimal pesoTotaleOriginale;
    private BigDecimal residuoTotale;

    public ConsumoMaterialeDto() {
    }

    public ConsumoMaterialeDto(String materiale, BigDecimal consumoTotale,
                               BigDecimal pesoTotaleOriginale, BigDecimal residuoTotale) {
        this.materiale = materiale;
        this.consumoTotale = consumoTotale;
        this.pesoTotaleOriginale = pesoTotaleOriginale;
        this.residuoTotale = residuoTotale;
    }

    public String getMateriale() {
        return materiale;
    }

    public void setMateriale(String materiale) {
        this.materiale = materiale;
    }

    public BigDecimal getConsumoTotale() {
        return consumoTotale;
    }

    public void setConsumoTotale(BigDecimal consumoTotale) {
        this.consumoTotale = consumoTotale;
    }

    public BigDecimal getPesoTotaleOriginale() {
        return pesoTotaleOriginale;
    }

    public void setPesoTotaleOriginale(BigDecimal pesoTotaleOriginale) {
        this.pesoTotaleOriginale = pesoTotaleOriginale;
    }

    public BigDecimal getResiduoTotale() {
        return residuoTotale;
    }

    public void setResiduoTotale(BigDecimal residuoTotale) {
        this.residuoTotale = residuoTotale;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ConsumoMaterialeDto that = (ConsumoMaterialeDto) o;
        return Objects.equals(materiale, that.materiale)
                && Objects.equals(consumoTotale, that.consumoTotale)
                && Objects.equals(pesoTotaleOriginale, that.pesoTotaleOriginale)
                && Objects.equals(residuoTotale, that.residuoTotale);
    }

    @Override
    public int hashCode() {
        return Objects.hash(materiale, consumoTotale, pesoTotaleOriginale, residuoTotale);
    }

    @Override
    public String toString() {
        return "ConsumoMaterialeDto{"
                + "materiale='" + materiale + '\''
                + ", consumoTotale=" + consumoTotale
                + ", pesoTotaleOriginale=" + pesoTotaleOriginale
                + ", residuoTotale=" + residuoTotale
                + '}';
    }
}
