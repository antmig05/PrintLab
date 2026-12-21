package com.printlab.validation.handler;

import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/**
 * Handler RB-3: verifica che la somma dei pesi consumati richiesti per la stampa
 * non superi la somma dei pesi originali delle bobine associate.
 * <p>
 * L'handler confronta:
 * <ul>
 *   <li>{@code Somma(peso_consumato per stampa)}</li>
 *   <li>{@code Somma(peso_originale bobine associate)}</li>
 * </ul>
 * Se il totale dei consumi eccede il totale dei pesi originali delle bobine,
 * l'esecuzione si interrompe lanciando una {@link ValidationException} con codice
 * HTTP {@code 409} (Conflict) e codice regola {@code RB-3}.
 *
 * @see ValidationHandler
 * @see ValidationContext
 * @see ValidationException
 */
@Component
public class Rb3Handler implements ValidationHandler {

    @Override
    public void handle(ValidationContext context) throws ValidationException {
        BigDecimal totaleConsumato = context.getTotalePesoConsumato();
        BigDecimal totalePesoOriginale = context.getTotalePesoOriginaleAssociate();

        if (totaleConsumato == null || totalePesoOriginale == null) {
            throw new ValidationException(
                    "Impossibile eseguire il controllo RB-3: dati di consumo o peso originale mancanti",
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "RB-3"
            );
        }

        if (totaleConsumato.compareTo(BigDecimal.ZERO) > 0
                && totaleConsumato.compareTo(totalePesoOriginale) > 0) {

            throw new ValidationException(
                    String.format(
                            "Somma consumi richiesta %s g eccede il peso totale delle bobine associate %s g",
                            totaleConsumato,
                            totalePesoOriginale
                    ),
                    HttpStatus.CONFLICT,
                    "RB-3"
            );
        }
    }
}
