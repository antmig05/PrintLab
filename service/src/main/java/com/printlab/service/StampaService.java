package com.printlab.service;

import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.StampaFilamento;
import com.printlab.repository.FilamentoRepository;
import com.printlab.repository.StampaFilamentoRepository;
import com.printlab.repository.StampaRepository;
import com.printlab.validation.chain.PrintValidationChain;
import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service per la gestione delle stampe 3D (Fase 3, task 3.6 e Fase 5, task 5.3).
 * <p>
 * Espone {@link #salvaStampa(Stampa3D, List)} che esegue la
 * {@link PrintValidationChain} (RB-2 &rarr; RB-3 &rarr; RB-1 &rarr; RB-4) prima
 * di persistere la stampa e le associazioni a {@link StampaFilamento}.
 * <p>
 * Questa versione base integra la catena di validazione; il task 5.3 completer&agrave;
 * il service con lettura, filtri RF-10 e altre operazioni di CRUD.
 *
 * @see PrintValidationChain
 * @see ValidationContext
 * @see ValidationException
 */
@Service
@Transactional
public class StampaService {

    private final PrintValidationChain printValidationChain;
    private final StampaRepository stampaRepository;
    private final FilamentoRepository filamentoRepository;
    private final StampaFilamentoRepository stampaFilamentoRepository;

    public StampaService(PrintValidationChain printValidationChain,
                         StampaRepository stampaRepository,
                         FilamentoRepository filamentoRepository,
                         StampaFilamentoRepository stampaFilamentoRepository) {
        this.printValidationChain = printValidationChain;
        this.stampaRepository = stampaRepository;
        this.filamentoRepository = filamentoRepository;
        this.stampaFilamentoRepository = stampaFilamentoRepository;
    }

    /**
     * Salva una nuova stampa 3D dopo aver eseguito la catena di validazione
     * delle regole di business (RB-1, RB-2, RB-3, RB-4).
     * <p>
     * Il flusso &egrave;:
     * <ol>
     *   <li>popola il {@link ValidationContext} con stampa, consumi e filamenti recuperati dal DB;</li>
     *   <li>esegue {@link PrintValidationChain#execute(ValidationContext)};</li>
     *   <li>se la catena passa, persiste la stampa, aggiorna i filamenti (peso residuo,
     *       consumato totale, percentuale utilizzo) e crea le associazioni {@link StampaFilamento};</li>
     *   <li>se la catena fallisce, propaga la {@link ValidationException} con il codice
     *       HTTP appropriato (422 per RB-2, 409 per RB-3).</li>
     * </ol>
     *
     * @param stampa   stampa da registrare (con dati di base: nome, esito, ecc.)
     * @param consumi  consumi di filamento richiesti, uno per ogni bobina utilizzata
     * @return la stampa salvata con id assegnato e consumo totale calcolato
     * @throws ValidationException se RB-2 o RB-3 falliscono (422 / 409)
     */
    public Stampa3D salvaStampa(Stampa3D stampa,
                                List<ValidationContext.FilamentoConsumo> consumi) throws ValidationException {
        // ------------------------------------------------------------------
        // 1. Popolamento contesto di validazione
        // ------------------------------------------------------------------
        ValidationContext context = new ValidationContext(stampa);

        for (ValidationContext.FilamentoConsumo consumo : consumi) {
            context.aggiungiConsumo(consumo.getIdFilamento(), consumo.getPesoConsumato());

            Optional<Filamento> filamentoOpt = filamentoRepository.findById(consumo.getIdFilamento());
            if (filamentoOpt.isEmpty()) {
                throw new ValidationException(
                        "Filamento id " + consumo.getIdFilamento() + " non trovato nel database",
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "RB-2"
                );
            }
            context.associaFilamento(filamentoOpt.get());
        }

        // ------------------------------------------------------------------
        // 2. Esecuzione catena di validazione (RB-2 -> RB-3 -> RB-1 -> RB-4)
        // ------------------------------------------------------------------
        printValidationChain.execute(context);

        // ------------------------------------------------------------------
        // 3. Persistenza: stampa, aggiornamento filamenti, associazioni
        // ------------------------------------------------------------------
        Stampa3D salvata = stampaRepository.save(stampa);

        BigDecimal consumoTotale = BigDecimal.ZERO;

        for (ValidationContext.FilamentoConsumo consumo : consumi) {
            consumoTotale = consumoTotale.add(consumo.getPesoConsumato());

            // Il filamento nel contesto &egrave; gi&agrave; stato aggiornato da RB-1 (peso residuo, consumato totale, percentuale)
            Filamento filamento = context.getFilamento(consumo.getIdFilamento());
            filamentoRepository.save(filamento);

            StampaFilamento associazione = new StampaFilamento(
                    null,
                    salvata.getId(),
                    consumo.getIdFilamento(),
                    consumo.getPesoConsumato(),
                    LocalDateTime.now()
            );
            stampaFilamentoRepository.save(associazione);
        }

        salvata.setConsumoTotaleFilamento(consumoTotale);
        return stampaRepository.save(salvata);
    }
}
