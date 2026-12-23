package com.printlab.validation.handler;

import com.printlab.model.Filamento;
import com.printlab.observer.FilamentoEvent;
import com.printlab.observer.ObservationManager;
import com.printlab.validation.context.ValidationContext;
import org.springframework.stereotype.Component;

/**
 * Handler RB-4: verifica se, dopo l'aggiornamento del peso residuo (RB-1), il
 * residuo di qualche bobina &egrave; sceso sotto la soglia di allarme.
 * <p>
 * RB-4 non &egrave; una regola di blocco: se la soglia &egrave; superata, l'handler
 * **non lancia eccezione** e non interrompe la catena. Si limita a tracciare nel
 * contesto gli id dei filamenti sotto soglia, cos&igrave; che il service chiamante
 * (o in futuro {@code ObservationManager}, Fase 4 - pattern Observer) possa
 * notificare i controller UI (S1, S2, S3) per aggiornare gli indicatori visivi:
 * <ul>
 *   <li>ROSSO se {@code peso_residuo < soglia_allarme}</li>
 *   <li>GIALLO se {@code peso_residuo < 30% * peso_originale}</li>
 *   <li>VERDE altrimenti</li>
 * </ul>
 *
 * @see ValidationHandler
 * @see ValidationContext#aggiungiFilamentoSottoSoglia(Long)
 * @see com.printlab.model.Filamento#isSottoSogliaAllarme()
 * @see com.printlab.model.Filamento#getStatoIndicatore()
 */
@Component
public class Rb4Handler implements ValidationHandler {

    @Override
    public void handle(ValidationContext context) {
        for (ValidationContext.FilamentoConsumo consumo : context.getConsumi()) {
            Long idFilamento = consumo.getIdFilamento();
            Filamento filamento = context.getFilamento(idFilamento);
            if (filamento == null) {
                continue;
            }

            // Se il residuo aggiornato (da RB-1) è sotto la soglia, registra l'allarme.
            if (filamento.isSottoSogliaAllarme()) {
                context.aggiungiFilamentoSottoSoglia(idFilamento);

                // Notifica Observer (RB-4): avvisa S1, S2, S3 del cambio di peso_residuo
                // così gli indicatori visivi possono aggiornarsi (rosso/giallo/verde).
                FilamentoEvent evento = new FilamentoEvent(
                        idFilamento,
                        filamento.getNome(),
                        FilamentoEvent.TipoModifica.PESO_RESIDUO,
                        "peso_residuo",
                        null, // vecchio valore non tracciato nel contesto di validazione
                        filamento.getPesoResiduo()
                );
                ObservationManager.getInstance().notifyObservers(evento);
            }
        }
    }
}
