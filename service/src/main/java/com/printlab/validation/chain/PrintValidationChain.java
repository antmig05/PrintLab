package com.printlab.validation.chain;

import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import com.printlab.validation.handler.Rb1Handler;
import com.printlab.validation.handler.Rb2Handler;
import com.printlab.validation.handler.Rb3Handler;
import com.printlab.validation.handler.Rb4Handler;
import org.springframework.stereotype.Component;

/**
 * Assemblaggio della catena di validazione delle regole di business per il
 * salvataggio di una stampa 3D (task 3.6 - Fase 3).
 * <p>
 * L'ordine di esecuzione degli handler &egrave;:
 * <ol>
 *   <li>{@link Rb2Handler} - consumo per bobina &le; residuo disponibile (errore 422)</li>
 *   <li>{@link Rb3Handler} - somma consumi &le; somma pesi originali bobine (errore 409)</li>
 *   <li>{@link Rb1Handler} - aggiornamento automatico peso_residuo, peso_consumato_totale, percentuale_utilizzo</li>
 *   <li>{@link Rb4Handler} - controllo soglia allarme e tracciamento filamenti sotto soglia (Observer RB-4)</li>
 * </ol>
 * <p>
 * Se un handler lancia una {@link ValidationException}, la catena si interrompe
 * immediatamente e l'eccezione si propaga al chiamante.
 *
 * @see ValidationChain
 * @see ValidationContext
 * @see ValidationException
 */
@Component
public class PrintValidationChain {

    private final ValidationChain chain;

    /**
     * Costruisce la catena iniettando gli handler nell'ordine prescritto.
     *
     * @param rb2Handler handler RB-2
     * @param rb3Handler handler RB-3
     * @param rb1Handler handler RB-1
     * @param rb4Handler handler RB-4
     */
    public PrintValidationChain(Rb2Handler rb2Handler,
                                Rb3Handler rb3Handler,
                                Rb1Handler rb1Handler,
                                Rb4Handler rb4Handler) {
        this.chain = new ValidationChain()
                .addHandler(rb2Handler)
                .addHandler(rb3Handler)
                .addHandler(rb1Handler)
                .addHandler(rb4Handler);
    }

    /**
     * Esegue l'intera catena di validazione sul contesto fornito.
     *
     * @param context contesto di validazione (stampa, consumi, filamenti)
     * @throws ValidationException se una regola di business viene violata;
     *                             la catena si interrompe al primo errore
     */
    public void execute(ValidationContext context) throws ValidationException {
        chain.execute(context);
    }

    /**
     * Restituisce la catena sottostante (utile per test o ispezione).
     *
     * @return catena di validazione configurata
     */
    public ValidationChain getChain() {
        return chain;
    }
}
