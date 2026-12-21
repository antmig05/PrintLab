package com.printlab.validation.handler;

import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;

/**
 * Interfaccia base per gli handler della catena di responsabilit&agrave; di
 * validazione delle regole di business (RB-1, RB-2, RB-3, RB-4).
 * <p>
 * Ogni handler concreto implementa una singola regola di business. L'esecuzione
 * avviene tramite {@link com.printlab.validation.chain.ValidationChain} che invoca
 * gli handler in sequenza:
 * <ul>
 *   <li>se la validazione fallisce, l'handler lancia una
 *       {@link ValidationException} con il codice HTTP appropriato
 *       (es. {@code 422} per RB-2, {@code 409} per RB-3) e la catena si interrompe;</li>
 *   <li>altrimenti l'handler restituisce normalmente e la catena prosegue con
 *       l'handler successivo.</li>
 * </ul>
 *
 * @see com.printlab.validation.chain.ValidationChain
 * @see com.printlab.validation.context.ValidationContext
 */
@FunctionalInterface
public interface ValidationHandler {

    /**
     * Esegue la validazione di una singola regola di business sul contesto fornito.
     *
     * @param context contesto di validazione contenente stampa, consumi e filamenti
     * @throws ValidationException se la regola di business non &egrave; soddisfatta.
     *                             L'eccezione contiene il codice HTTP da restituire al client
     *                             e interrompe l'esecuzione della catena.
     */
    void handle(ValidationContext context) throws ValidationException;
}
