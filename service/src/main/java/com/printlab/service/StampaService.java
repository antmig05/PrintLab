package com.printlab.service;

import com.printlab.controller.dto.StampaFilamentoDettaglioDto;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service per la gestione delle stampe 3D (Fase 3, task 3.6 e Fase 5, task 5.3).
 * <p>
 * Espone {@link #salvaStampa(Stampa3D, List)} che esegue la
 * {@link PrintValidationChain} (RB-2 &rarr; RB-3 &rarr; RB-1 &rarr; RB-4) prima
 * di persistere la stampa e le associazioni a {@link StampaFilamento}.
 * <p>
 * Completa il task 5.3 con metodi di lettura, filtri RF-10, dettaglio stampa
 * e calcolo consumo totale.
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
        BigDecimal consumoTotale = BigDecimal.ZERO;
        for (ValidationContext.FilamentoConsumo consumo : consumi) {
            consumoTotale = consumoTotale.add(consumo.getPesoConsumato());
        }
        stampa.setConsumoTotaleFilamento(consumoTotale);
        if (stampa.getDataCreazione() == null) {
            stampa.setDataCreazione(LocalDateTime.now());
        }

        Stampa3D salvata = stampaRepository.save(stampa);

        for (ValidationContext.FilamentoConsumo consumo : consumi) {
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

        return salvata;
    }

    // ------------------------------------------------------------------
    // Lettura e filtri (RF-10)
    // ------------------------------------------------------------------

    /**
     * Restituisce tutte le stampe presenti nel database.
     *
     * @return lista di stampe (mai {@code null})
     */
    @Transactional(readOnly = true)
    public List<Stampa3D> trovaTutti() {
        return stampaRepository.findAll();
    }

    /**
     * Conta il totale delle stampe presenti nel database.
     *
     * @return numero di stampe
     */
    @Transactional(readOnly = true)
    public long countStampe() {
        return stampaRepository.count();
    }

    /**
     * Restituisce la stampa con l'id indicato, se presente.
     *
     * @param id id della stampa (non {@code null})
     * @return {@link Optional} contenente la stampa, vuota se non trovata
     */
    @Transactional(readOnly = true)
    public Optional<Stampa3D> trovaPerId(Long id) {
        return stampaRepository.findById(id);
    }

    /**
     * Cerca stampe applicando filtri opzionali (RF-10).
     *
     * @param nome       filtro per nome contenente (case-insensitive, {@code null} = ignora)
     * @param esito      filtro per esito esatto ({@code null} = ignora)
     * @param materiale  filtro per materiale usato ({@code null} = ignora)
     * @param dataInizio filtro data creazione >= ({@code null} = ignora)
     * @param dataFine   filtro data creazione <= ({@code null} = ignora)
     * @return lista di stampe corrispondenti ai filtri (mai {@code null})
     */
    @Transactional(readOnly = true)
    public List<Stampa3D> cercaStampe(String nome,
                                      com.printlab.model.enums.EsitoStampa esito,
                                      String materiale,
                                      LocalDateTime dataInizio,
                                      LocalDateTime dataFine) {
        String esitoStr = (esito != null) ? esito.name() : null;
        return stampaRepository.cercaStampe(nome, esitoStr, materiale, dataInizio, dataFine);
    }

    /**
     * Calcola il consumo totale di filamento per una determinata stampa,
     * sommando i pesi consumati di tutte le bobine associate (RB-5 support).
     *
     * @param idStampa id della stampa (non {@code null})
     * @return consumo totale in grammi, o {@code BigDecimal.ZERO} se nessuna associazione
     * @throws IllegalArgumentException se la stampa non esiste
     */
    @Transactional(readOnly = true)
    public BigDecimal calcolaConsumoTotalePerStampa(Long idStampa) {
        if (!stampaRepository.existsById(idStampa)) {
            throw new IllegalArgumentException("Stampa id " + idStampa + " non trovata");
        }
        return stampaFilamentoRepository.sommaPesoConsumatoPerStampa(idStampa);
    }

    // ------------------------------------------------------------------
    // Filamenti usati da una stampa (nuovi endpoint REST)
    // ------------------------------------------------------------------

    /**
     * Restituisce le bobine utilizzate da una determinata stampa, con nome,
     * materiale e peso consumato per ciascuna.
     *
     * @param idStampa id della stampa (non {@code null})
     * @return lista di {@link StampaFilamentoDettaglioDto} (mai {@code null})
     * @throws IllegalArgumentException se la stampa non esiste
     */
    @Transactional(readOnly = true)
    public List<StampaFilamentoDettaglioDto> trovaFilamentiPerStampa(Long idStampa) {
        if (!stampaRepository.existsById(idStampa)) {
            throw new IllegalArgumentException("Stampa id " + idStampa + " non trovata");
        }

        List<StampaFilamento> associazioni = stampaFilamentoRepository.findByIdStampa(idStampa);
        List<StampaFilamentoDettaglioDto> risultato = new ArrayList<>();
        for (StampaFilamento sf : associazioni) {
            Filamento filamento = filamentoRepository.findById(sf.getIdFilamento()).orElse(null);
            if (filamento != null) {
                risultato.add(new StampaFilamentoDettaglioDto(
                        filamento.getId(),
                        filamento.getNome(),
                        filamento.getMateriale().name(),
                        sf.getPesoConsumato()
                ));
            }
        }
        return risultato;
    }

    /**
     * Restituisce tutte le associazioni stampa-filamento raggruppate per id
     * stampa, senza query N+1: carica tutti i filamenti in una mappa e tutte
     * le associazioni in un'unica query.
     *
     * @return mappa {@code idStampa -> lista di StampaFilamentoDettaglioDto}
     *         (mai {@code null})
     */
    @Transactional(readOnly = true)
    public Map<Long, List<StampaFilamentoDettaglioDto>> trovaFilamentiPerTutteLeStampe() {
        Map<Long, Filamento> filamentiMap = new HashMap<>();
        for (Filamento f : filamentoRepository.findAll()) {
            filamentiMap.put(f.getId(), f);
        }

        List<StampaFilamento> associazioni = stampaFilamentoRepository.findAll();
        Map<Long, List<StampaFilamentoDettaglioDto>> risultato = new LinkedHashMap<>();
        for (StampaFilamento sf : associazioni) {
            Filamento filamento = filamentiMap.get(sf.getIdFilamento());
            if (filamento == null) {
                continue;
            }
            StampaFilamentoDettaglioDto dto = new StampaFilamentoDettaglioDto(
                    filamento.getId(),
                    filamento.getNome(),
                    filamento.getMateriale().name(),
                    sf.getPesoConsumato()
            );
            risultato.computeIfAbsent(sf.getIdStampa(), k -> new ArrayList<>()).add(dto);
        }
        return risultato;
    }
}
