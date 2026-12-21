package com.printlab.validation.handler;

import com.printlab.model.Filamento;
import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/**
 * Handler RB-2: verifica che il consumo richiesto per ogni bobina non superi
 * il peso residuo attualmente disponibile.
 * <p>
 * Per ogni {@link ValidationContext.FilamentoConsumo} presente nel contesto,
 * l'handler recupera il filamento associato e confronta
 * {@code peso_consumato_richiesto} con {@code peso_residuo_attuale}.
 * <p>
 * Se per qualche bobina il consumo richiesto eccede il residuo, l'esecuzione
 * si interrompe lanciando una {@link ValidationException} con codice HTTP
 * {@code 422} (Unprocessable Entity) e codice regola {@code RB-2}.
 *
 * @see ValidationHandler
 * @see ValidationContext
 * @see ValidationException
 */
@Component
public class Rb2Handler implements ValidationHandler {

    @Override
    public void handle(ValidationContext context) throws ValidationException {
        for (ValidationContext.FilamentoConsumo consumo : context.getConsumi()) {
            Long idFilamento = consumo.getIdFilamento();
            BigDecimal pesoRichiesto = consumo.getPesoConsumato();

            Filamento filamento = context.getFilamento(idFilamento);
            if (filamento == null) {
                throw new ValidationException(
                        "Filamento id " + idFilamento + " non trovato nel contesto di validazione",
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "RB-2"
                );
            }

            BigDecimal residuo = filamento.getPesoResiduo();
            if (residuo == null || pesoRichiesto.compareTo(residuo) > 0) {
                throw new ValidationException(
                        String.format(
                                "Consumo filamento %s g eccede il residuo disponibile %s g per bobina '%s' (id=%d)",
                                pesoRichiesto,
                                residuo == null ? "non definito" : residuo,
                                filamento.getNome(),
                                idFilamento
                        ),
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "RB-2"
                );
            }
        }
    }
}
