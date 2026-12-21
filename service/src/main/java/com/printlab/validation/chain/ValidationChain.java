package com.printlab.validation.chain;

import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import com.printlab.validation.handler.ValidationHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Catena di responsabilit&agrave; per la validazione delle regole di business
 * prima del salvataggio di una stampa (RB-1, RB-2, RB-3, RB-4).
 * <p>
 * Gli handler vengono eseguiti nell'ordine in cui sono stati aggiunti. Il primo
 * handler che lancia una {@link ValidationException} interrompe la catena e
 * l'eccezione si propaga al chiamante (service/controller).
 * <p>
 * L'ordine consigliato per la catena completa di stampa &egrave;:
 * {@code RB-2} (peso consumato &le; residuo) &rarr;
 * {@code RB-3} (somma pesi &le; peso totale bobine) &rarr;
 * {@code RB-1} (aggiornamento residuo e consumato) &rarr;
 * {@code RB-4} (controllo soglia di allarme).
 *
 * @see ValidationHandler
 * @see ValidationContext
 * @see ValidationException
 */
public class ValidationChain {

    private final List<ValidationHandler> handler = new ArrayList<>();

    /**
     * Aggiunge un handler alla catena. Gli handler vengono eseguiti nell'ordine
     * di aggiunta.
     *
     * @param handler handler da aggiungere (non {@code null})
     * @return questa catena, per permettere chiamate concatenate
     * @throws NullPointerException se {@code handler} &egrave; {@code null}
     */
    public ValidationChain addHandler(ValidationHandler handler) {
        Objects.requireNonNull(handler, "handler non puo' essere null");
        this.handler.add(handler);
        return this;
    }

    /**
     * Esegue tutti gli handler della catena in sequenza sul contesto fornito.
     *
     * @param context contesto di validazione (non {@code null})
     * @throws ValidationException se un handler rileva una violazione di regola di business;
     *                             in tal caso la catena si interrompe immediatamente
     * @throws NullPointerException se {@code context} &egrave; {@code null}
     */
    public void execute(ValidationContext context) throws ValidationException {
        Objects.requireNonNull(context, "context non puo' essere null");
        for (ValidationHandler h : handler) {
            h.handle(context);
        }
    }

    /**
     * Restituisce il numero di handler registrati nella catena.
     *
     * @return numero di handler
     */
    public int size() {
        return handler.size();
    }

    /**
     * Restituisce una copia immutabile degli handler registrati, nell'ordine di esecuzione.
     *
     * @return lista degli handler
     */
    public List<ValidationHandler> getHandler() {
        return List.copyOf(handler);
    }

    /**
     * Rimuove tutti gli handler dalla catena.
     */
    public void clear() {
        handler.clear();
    }

    @Override
    public String toString() {
        return "ValidationChain{handler=" + handler + '}';
    }
}
