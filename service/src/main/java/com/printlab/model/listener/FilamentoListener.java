package com.printlab.model.listener;

import com.printlab.model.Filamento;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * JPA entity listener per l'entit&agrave; {@link Filamento}.
 * <p>
 * Gestisce:
 * <ul>
 *   <li>popolamento di {@code data_creazione} e aggiornamento di {@code ultima_modifica}</li>
 *   <li>valorizzazione default di {@code soglia_allarme} (100g, RB-4)</li>
 *   <li>ricalcolo dei campi derivati {@code peso_consumato_totale} e {@code percentuale_utilizzo} (RB-1, RB-6)</li>
 *   <li>controllo integrit&agrave; {@code peso_residuo <= peso_originale}</li>
 * </ul>
 */
public class FilamentoListener {

    private static final BigDecimal SOGLIA_ALLARME_DEFAULT = new BigDecimal("100");

    /**
     * Eseguito prima di ogni INSERT: imposta le date, la soglia default e ricalcola i campi derivati.
     */
    @PrePersist
    public void onPrePersist(Filamento filamento) {
        LocalDateTime now = LocalDateTime.now();

        if (filamento.getDataCreazione() == null) {
            filamento.setDataCreazione(now);
        }
        filamento.setUltimaModifica(now);

        if (filamento.getSogliaAllarme() == null) {
            filamento.setSogliaAllarme(SOGLIA_ALLARME_DEFAULT);
        }

        calcolaCampiDerivati(filamento);
    }

    /**
     * Eseguito prima di ogni UPDATE: aggiorna {@code ultima_modifica} e ricalcola i campi derivati.
     */
    @PreUpdate
    public void onPreUpdate(Filamento filamento) {
        filamento.setUltimaModifica(LocalDateTime.now());
        calcolaCampiDerivati(filamento);
    }

    /**
     * Ricalcola i campi derivati della bobina:
     * <ul>
     *   <li>{@code peso_consumato_totale = peso_originale - peso_residuo}</li>
     *   <li>{@code percentuale_utilizzo = (peso_consumato_totale / peso_originale) * 100}</li>
     * </ul>
     * Verifica inoltre l'integrit&agrave; {@code peso_residuo <= peso_originale}.
     *
     * @throws IllegalStateException se i dati non sono coerenti
     */
    private void calcolaCampiDerivati(Filamento filamento) {
        BigDecimal pesoOriginale = filamento.getPesoOriginale();
        BigDecimal pesoResiduo = filamento.getPesoResiduo();

        if (pesoOriginale == null || pesoOriginale.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Il peso originale deve essere maggiore di zero per calcolare i campi derivati.");
        }

        if (pesoResiduo == null) {
            throw new IllegalStateException("Il peso residuo non puo' essere nullo.");
        }

        if (pesoResiduo.compareTo(pesoOriginale) > 0) {
            throw new IllegalStateException(
                    "Il peso residuo (" + pesoResiduo + " g) non puo' superare il peso originale ("
                            + pesoOriginale + " g).");
        }

        // peso_consumato_totale = peso_originale - peso_residuo (RB-1 / RB-6)
        BigDecimal pesoConsumatoTotale = pesoOriginale.subtract(pesoResiduo).max(BigDecimal.ZERO);
        filamento.setPesoConsumatoTotale(pesoConsumatoTotale.setScale(2, RoundingMode.HALF_UP));

        // percentuale_utilizzo = (peso_consumato_totale / peso_originale) * 100 (RB-6)
        BigDecimal percentuale = pesoConsumatoTotale
                .divide(pesoOriginale, 6, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);
        filamento.setPercentualeUtilizzo(percentuale);
    }
}
