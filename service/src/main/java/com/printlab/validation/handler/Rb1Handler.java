package com.printlab.validation.handler;

import com.printlab.model.Filamento;
import com.printlab.validation.context.ValidationContext;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Handler RB-1: aggiorna automaticamente i campi derivati di ogni bobina dopo
 * che le validazioni RB-2 e RB-3 sono state superate.
 * <p>
 * Per ogni {@link ValidationContext.FilamentoConsumo} presente nel contesto,
 * l'handler aggiorna sul filamento associato (in memoria):
 * <ul>
 *   <li>{@code peso_residuo} &rarr; {@code peso_residuo - peso_consumato_richiesto}</li>
 *   <li>{@code peso_consumato_totale} &rarr; {@code peso_consumato_totale + peso_consumato_richiesto}</li>
 *   <li>{@code percentuale_utilizzo} &rarr; {@code (peso_consumato_totale / peso_originale) * 100}</li>
 * </ul>
 * <p>
 * L'aggiornamento avviene sugli oggetti {@link Filamento} già recuperati nel
 * contesto; la persistenza sul database spetta al service chiamante (tramite
 * i repository) dopo l'esecuzione completa della catena.
 * <p>
 * Dopo l'aggiornamento, l'handler predispone il contesto per l'emissione
 * dell'evento Observer RB-4 (notifica livello basso filamento), che sar&agrave;
 * gestita a partire dalla Fase 4 (pattern Observer).
 *
 * @see ValidationHandler
 * @see ValidationContext
 * @see com.printlab.model.Filamento#isSottoSogliaAllarme()
 * @see com.printlab.model.Filamento#getStatoIndicatore()
 */
@Component
public class Rb1Handler implements ValidationHandler {

    private static final BigDecimal CENTO = new BigDecimal("100");

    @Override
    public void handle(ValidationContext context) {
        for (ValidationContext.FilamentoConsumo consumo : context.getConsumi()) {
            Long idFilamento = consumo.getIdFilamento();
            BigDecimal pesoConsumato = consumo.getPesoConsumato();

            Filamento filamento = context.getFilamento(idFilamento);
            if (filamento == null) {
                continue;
            }

            BigDecimal pesoResiduoAttuale = filamento.getPesoResiduo();
            BigDecimal pesoConsumatoTotaleAttuale = filamento.getPesoConsumatoTotale();
            BigDecimal pesoOriginale = filamento.getPesoOriginale();

            // Aggiornamento peso residuo (non può scendere sotto zero: già validato da RB-2)
            BigDecimal nuovoPesoResiduo = pesoResiduoAttuale == null
                    ? BigDecimal.ZERO
                    : pesoResiduoAttuale.subtract(pesoConsumato);
            filamento.setPesoResiduo(nuovoPesoResiduo);

            // Aggiornamento peso consumato totale
            BigDecimal nuovoPesoConsumatoTotale = pesoConsumatoTotaleAttuale == null
                    ? pesoConsumato
                    : pesoConsumatoTotaleAttuale.add(pesoConsumato);
            filamento.setPesoConsumatoTotale(nuovoPesoConsumatoTotale);

            // Calcolo percentuale di utilizzo: (consumato_totale / peso_originale) * 100
            if (pesoOriginale != null && pesoOriginale.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal percentuale = nuovoPesoConsumatoTotale
                        .divide(pesoOriginale, 4, RoundingMode.HALF_UP)
                        .multiply(CENTO)
                        .setScale(2, RoundingMode.HALF_UP);
                filamento.setPercentualeUtilizzo(percentuale);
            } else {
                filamento.setPercentualeUtilizzo(BigDecimal.ZERO);
            }

            // Aggiornamento timestamp di modifica (il listener JPA gestisce ultima_modifica
            // in fase di persistenza; qui segnaliamo il cambio per coerenza del contesto)
            filamento.setUltimaModifica(LocalDateTime.now());
        }

        // Segna il contesto come validato: RB-1 è l'ultimo handler di mutazione
        // prima di RB-4 (che solo osserva, non modifica).
        context.setValidato(true);

        // ------------------------------------------------------------------
        // Gancio per l'evento Observer RB-4 (Fase 4 - pattern Observer).
        // Quando ObservationManager sarà implementato, qui verr&agrave;
        // notificato il cambiamento di peso_residuo per ogni filamento
        // affinché i controller UI (S1, S2, S3) aggiornino gli indicatori
        // visivi (rosso < soglia, giallo < 30%, verde ok).
        // ------------------------------------------------------------------
    }
}
