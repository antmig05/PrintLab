package com.printlab.facade;

import com.printlab.controller.dto.StampaFilamentoDettaglioDto;
import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.StampaFilamento;
import com.printlab.model.enums.EsitoStampa;
import com.printlab.model.enums.Materiale;
import com.printlab.model.enums.ProblemaComune;
import com.printlab.repository.FilamentoRepository;
import com.printlab.repository.StampaFilamentoRepository;
import com.printlab.repository.StampaRepository;
import com.printlab.repository.dto.ConsumoMaterialeDto;
import com.printlab.service.FilamentoService;
import com.printlab.service.StampaService;
import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Facade unificato per le 3 UI JavaFX (S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine).
 * <p>
 * Nasconde la complessità del backend (repository, service, catena di validazione,
 * Observer) dietro un'unica interfaccia. I controller UI non chiamano mai
 * direttamente repository o service: passano sempre attraverso questo facade.
 * <p>
 * Metodi esposti:
 * <ul>
 *   <li>{@link #inizializzaDatabase()} - inizializzazione da {@code initial-data.json}</li>
 *   <li>{@link #caricaFilamenti()} - lista tutte le bobine</li>
 *   <li>{@link #salvaStampa(Stampa3D, List)} - registra stampa con validazione RB-1..RB-4</li>
 *   <li>{@link #eliminaBobina(Long)} - elimina bobina con controllo referenze</li>
 *   <li>{@link #cercaStampe(String, EsitoStampa, String, LocalDateTime, LocalDateTime)} - filtri RF-10</li>
 *   <li>{@link #getStatoSalute()} - health check endpoint /health</li>
 *   <li>{@link #ottieniConsumoMateriale()} - consumo cumulativo per materiale (RB-5)</li>
 *   <li>{@link #ottieniPercentualeFilamento(Long)} - percentuale utilizzo bobina (RB-6)</li>
 * </ul>
 *
 * @see StampaService
 * @see FilamentoRepository
 * @see StampaRepository
 * @see StampaFilamentoRepository
 * @see PrintLabFacade#inizializzaDatabase()
 */
@Component
public class PrintLabFacade {

    private static final String INITIAL_DATA_PATH = "/data/initial-data.json";

    private final StampaService stampaService;
    private final FilamentoService filamentoService;
    private final FilamentoRepository filamentoRepository;
    private final StampaRepository stampaRepository;
    private final StampaFilamentoRepository stampaFilamentoRepository;
    private final Gson gson;

    @Value("${llm.api-key:}")
    private String nvidiaApiKey;

    public PrintLabFacade(StampaService stampaService,
                          FilamentoService filamentoService,
                          FilamentoRepository filamentoRepository,
                          StampaRepository stampaRepository,
                          StampaFilamentoRepository stampaFilamentoRepository) {
        this.stampaService = stampaService;
        this.filamentoService = filamentoService;
        this.filamentoRepository = filamentoRepository;
        this.stampaRepository = stampaRepository;
        this.stampaFilamentoRepository = stampaFilamentoRepository;
        this.gson = new Gson();
    }

    // ------------------------------------------------------------------
    // Inizializzazione database
    // ------------------------------------------------------------------

    /**
     * Popola il database da {@code data/initial-data.json} se e soltanto se il
     * database {@code Filamento} è ancora vuoto (nessun record).
     * <p>
     * Se il database già contiene dati, lascia invariato l'esistente
     * per proteggere le personalizzazioni utente (distinzione avvio automatico
     * vs bottone manuale "Inizializza DB", RF-15 / Scenario 3.4).
     * <p>
     * Questa è la modalità <b>automatica</b> (usata all'avvio, task 8.1).
     *
     * @return mappa con i conteggi finali {@code {bobine, stampe}}
     */
    @Transactional //Con transactional indichiamo che questo metodo viene eseguito come transazione database atomica. Dice esplicitamente esegui questo metodo in una transazione database
    public Map<String, Integer> inizializzaDatabase() {
        long bobineEsistenti = filamentoRepository.countFilamentiPresenti();

        if (bobineEsistenti > 0) {
            // DB già popolato: non sovrascrivere i dati utente
            return Map.of(
                    "bobine", Math.toIntExact(filamentoRepository.countFilamenti()),
                    "stampe", Math.toIntExact(stampaRepository.countStampe())
            );
        }

        caricaDaJson();

        return Map.of(
                "bobine", Math.toIntExact(filamentoRepository.countFilamenti()),
                "stampe", Math.toIntExact(stampaRepository.countStampe())
        );
    }

    /**
     * Esegue l'inizializzazione <b>manuale</b> (bottone "Inizializza DB").
     * Cancella SEMPRE tutti i dati (tutte le tabelle: {@code StampaFilamento},
     * {@code Stampa3D}, {@code Filamento}) e li ricarica da {@code initial-data.json}.
     * <p>
     * Diverso dall'inizializzazione automatica all'avvio (vedi {@link #inizializzaDatabase()}):
     * questa operazione sovrascrive qualsiasi dato esistente e restituisce sempre 200 OK.
     *
     * @return mappa con i conteggi finali {@code {bobine, stampe}}
     */
    @Transactional
    public Map<String, Integer> inizializzaDatabaseManuale() {
        // Cancella TUTTI i dati (reset completo), rispettando l'ordine delle FK:
        // prima le associazioni, poi stampe e filamenti.
        // deleteAllInBatch esegue subito le DELETE SQL prima dei successivi INSERT
        // (evitando violazioni del vincolo UNIQUE su filamenti.nome).
        stampaFilamentoRepository.deleteAllInBatch();
        stampaRepository.deleteAllInBatch();
        filamentoRepository.deleteAllInBatch();

        caricaDaJson();

        return Map.of(
                "bobine", Math.toIntExact(filamentoRepository.countFilamenti()),
                "stampe", Math.toIntExact(stampaRepository.countStampe()),
                "associazioni", Math.toIntExact(stampaFilamentoRepository.count())
        );
    }

    /**
     * Carica i dati da {@code data/initial-data.json} nel database.
     * <p>
     * Inserisce filamenti (tramite {@link FilamentoService}), stampe e
     * associazioni stampa-filamento. Utilizzato sia dalla modalità automatica
     * che da quella manuale.
     */
    private void caricaDaJson() {
        Map<String, Object> dati;
        try {
            ClassPathResource resource = new ClassPathResource(INITIAL_DATA_PATH);
            try (InputStreamReader reader = new InputStreamReader(
                    resource.getInputStream(), StandardCharsets.UTF_8)) {
                dati = gson.fromJson(JsonParser.parseReader(reader), Map.class);
            }
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Impossibile leggere il file di dati iniziali " + INITIAL_DATA_PATH + ": " + e.getMessage(), e);
        }

        // 1. Inserisci filamenti tramite FilamentoService (applica validazioni e soglia default)
        Map<Long, Long> mappaFilamentiId = new HashMap<>();
        List<Map<String, Object>> filamentiJson = (List<Map<String, Object>>) dati.get("filamenti");
        if (filamentiJson != null) {
            mappaFilamentiId = filamentoService.inizializzaDaJson(filamentiJson);
        }

        // 2. Inserisci stampe
        Map<Long, Long> mappaStampeId = new HashMap<>();
        List<Map<String, Object>> stampeJson = (List<Map<String, Object>>) dati.get("stampe");
        if (stampeJson != null) {
            for (Map<String, Object> s : stampeJson) {
                Long jsonId = asLong(s.get("id"));
                ProblemaComune problemaComune = null;
                Object pc = s.get("problema_comune");
                if (pc != null) {
                    problemaComune = ProblemaComune.daEtichetta(asString(pc));
                }
                Stampa3D stampa = new Stampa3D(
                        null,
                        asString(s.get("nome")),
                        EsitoStampa.daEtichetta(asString(s.get("esito"))),
                        asString(s.get("descrizione")),
                        asLocalDateTime(s.get("data_creazione")),
                        problemaComune,
                        asString(s.get("llm_diagnosis_json")),
                        asBigDecimal(s.get("consumo_totale_filamento"))
                );
                Stampa3D salvata = stampaRepository.save(stampa);
                if (jsonId != null) {
                    mappaStampeId.put(jsonId, salvata.getId());
                }
            }
        }

        // 3. Inserisci associazioni stampa-filamento mappando gli ID JSON agli ID generati dal DB
        List<Map<String, Object>> associazioniJson = (List<Map<String, Object>>) dati.get("stampeFilamento");
        if (associazioniJson != null) {
            for (Map<String, Object> a : associazioniJson) {
                Long jsonIdStampa = asLong(a.get("id_stampa"));
                Long jsonIdFilamento = asLong(a.get("id_filamento"));
                Long idStampa = mappaStampeId.getOrDefault(jsonIdStampa, jsonIdStampa);
                Long idFilamento = mappaFilamentiId.getOrDefault(jsonIdFilamento, jsonIdFilamento);
                StampaFilamento associazione = new StampaFilamento(
                        null,
                        idStampa,
                        idFilamento,
                        asBigDecimal(a.get("peso_consumato")),
                        asLocalDateTime(a.get("data_assegnazione"))
                );
                stampaFilamentoRepository.save(associazione);
            }
        }
    }

    // ------------------------------------------------------------------
    // Filamenti
    // ------------------------------------------------------------------

    /**
     * Restituisce tutti i filamenti (bobine) presenti nel database.
     *
     * @return lista di filamenti (mai {@code null})
     */
    @Transactional(readOnly = true)
    public List<Filamento> caricaFilamenti() {
        return filamentoService.trovaTutti();
    }

    /**
     * Elimina una bobina se non ha associazioni con stampe (referenze).
     * <p>
     * Se il filamento risulta utilizzato in almeno una stampa, l'eliminazione
     * viene bloccata per preservare l'integrità dei dati storici.
     *
     * @param id id della bobina da eliminare (non {@code null})
     * @return {@code true} se l'eliminazione &egrave; avvenuta, {@code false} se bloccata
     * @throws IllegalArgumentException se il filamento non esiste
     */
    @Transactional
    public boolean eliminaBobina(Long id) {
        return filamentoService.elimina(id);
    }

    /**
     * Crea una nuova bobina di filamento.
     * <p>
     * Applica validazione nome univoco (RF-1, RF-8) e soglia di allarme default 100g (RB-4).
     *
     * @param filamento filamento da creare (non {@code null}, id solitamente {@code null})
     * @return il filamento creato con id assegnato
     * @throws IllegalArgumentException se il nome non &egrave; univoco o i dati non sono validi (400)
     */
    @Transactional
    public Filamento salvaFilamento(Filamento filamento) {
        return filamentoService.salva(filamento);
    }

    /**
     * Aggiorna una bobina di filamento esistente.
     * <p>
     * Applica validazione nome univoco (RF-1, RF-8).
     *
     * @param id        id della bobina da aggiornare (non {@code null})
     * @param filamento filamento con i nuovi valori (non {@code null})
     * @return il filamento aggiornato
     * @throws IllegalArgumentException se il filamento non esiste (404) o il nome non &egrave; univoco (400)
     */
    @Transactional
    public Filamento aggiornaFilamento(Long id, Filamento filamento) {
        return filamentoService.aggiorna(id, filamento);
    }

    /**
     * Restituisce una bobina di filamento per id.
     *
     * @param id id della bobina (non {@code null})
     * @return il filamento trovato
     * @throws IllegalArgumentException se il filamento non esiste (404)
     */
    @Transactional(readOnly = true)
    public Filamento trovaFilamentoPerId(Long id) {
        return filamentoService.trovaPerId(id)
                .orElseThrow(() -> new IllegalArgumentException("Filamento id " + id + " non trovato"));
    }

    // ------------------------------------------------------------------
    // Stampe
    // ------------------------------------------------------------------

    /**
     * Salva una nuova stampa 3D dopo aver eseguito la catena di validazione
     * delle regole di business (RB-1, RB-2, RB-3, RB-4).
     * <p>
     * Il flusso interno:
     * <ol>
     *   <li>popola il {@link ValidationContext} con stampa, consumi e filamenti recuperati dal DB;</li>
     *   <li>esegue la {@link com.printlab.validation.chain.PrintValidationChain};</li>
     *   <li>se la catena passa, persiste stampa, aggiorna filamenti e crea associazioni;</li>
     *   <li>se fallisce, propaga la {@link ValidationException} (422 per RB-2, 409 per RB-3).</li>
     * </ol>
     *
     * @param stampa   stampa da registrare (nome, esito, descrizione, ecc.)
     * @param consumi  consumi di filamento richiesti, uno per ogni bobina utilizzata
     * @return la stampa salvata con id assegnato e consumo totale calcolato
     * @throws ValidationException se RB-2 o RB-3 falliscono (422 / 409)
     */
    @Transactional
    public Stampa3D salvaStampa(Stampa3D stampa,
                                List<ValidationContext.FilamentoConsumo> consumi) throws ValidationException {
        return stampaService.salvaStampa(stampa, consumi);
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
                                      EsitoStampa esito,
                                      String materiale,
                                      LocalDateTime dataInizio,
                                      LocalDateTime dataFine) {
        return stampaService.cercaStampe(nome, esito, materiale, dataInizio, dataFine);
    }

    /**
     * Restituisce tutte le stampe presenti nel database.
     *
     * @return lista di stampe (mai {@code null})
     */
    @Transactional(readOnly = true)
    public List<Stampa3D> trovaTuttiStampe() {
        return stampaService.trovaTutti();
    }

    /**
     * Restituisce la stampa con l'id indicato.
     *
     * @param id id della stampa (non {@code null})
     * @return la stampa trovata
     * @throws IllegalArgumentException se la stampa non esiste (404)
     */
    @Transactional(readOnly = true)
    public Stampa3D trovaStampaPerId(Long id) {
        return stampaService.trovaPerId(id)
                .orElseThrow(() -> new IllegalArgumentException("Stampa id " + id + " non trovata"));
    }

    /**
     * Restituisce le bobine utilizzate da una determinata stampa.
     *
     * @param idStampa id della stampa (non {@code null})
     * @return lista di {@link StampaFilamentoDettaglioDto} (mai {@code null})
     * @throws IllegalArgumentException se la stampa non esiste
     */
    @Transactional(readOnly = true)
    public List<StampaFilamentoDettaglioDto> trovaFilamentiPerStampa(Long idStampa) {
        return stampaService.trovaFilamentiPerStampa(idStampa);
    }

    /**
     * Restituisce tutte le associazioni stampa-filamento raggruppate per id
     * stampa, senza query N+1.
     *
     * @return mappa {@code idStampa -> lista di StampaFilamentoDettaglioDto}
     *         (mai {@code null})
     */
    @Transactional(readOnly = true)
    public Map<Long, List<StampaFilamentoDettaglioDto>> trovaFilamentiPerTutteLeStampe() {
        return stampaService.trovaFilamentiPerTutteLeStampe();
    }

    // ------------------------------------------------------------------
    // Health check (RF-16)
    // ------------------------------------------------------------------

    /**
     * Restituisce lo stato di salute del servizio.
     *
     * @return mappa con chiavi:
     *         <ul>
     *           <li>{@code stato} - "OK" se il database risponde</li>
     *           <li>{@code record} - mappa {@code {bobine, stampe}} con i conteggi</li>
     *           <li>{@code llmConfigurato} - {@code true} se la chiave API NVIDIA &egrave; impostata</li>
     *         </ul>
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getStatoSalute() {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("bobine", Math.toIntExact(filamentoService.countFilamenti()));
        record.put("stampe", Math.toIntExact(stampaService.countStampe()));
        record.put("associazioni", Math.toIntExact(stampaFilamentoRepository.count()));

        Map<String, Object> risultato = new LinkedHashMap<>();
        risultato.put("stato", "ok");
        risultato.put("record", record);
        risultato.put("llmConfigurato", nvidiaApiKey != null && !nvidiaApiKey.isBlank());
        return risultato;
    }

    /**
     * Indica se la chiave API NVIDIA &egrave; configurata.
     *
     * @return {@code true} se la chiave API &egrave; impostata e non vuota
     */
    public boolean isLlmConfigurato() {
        return nvidiaApiKey != null && !nvidiaApiKey.isBlank();
    }

    // ------------------------------------------------------------------
    // RB-5: Consumo materiale
    // ------------------------------------------------------------------

    /**
     * Restituisce il consumo cumulativo raggruppato per materiale (RB-5).
     *
     * @return lista di {@link ConsumoMaterialeDto}, uno per materiale
     */
    @Transactional(readOnly = true)
    public List<ConsumoMaterialeDto> ottieniConsumoMateriale() {
        List<Object[]> raw = filamentoRepository.consumoPerMaterialeRaw();
        List<ConsumoMaterialeDto> result = new ArrayList<>();
        for (Object[] riga : raw) {
            ConsumoMaterialeDto dto = new ConsumoMaterialeDto();
            dto.setMateriale(asString(riga[0]));
            dto.setConsumoTotale(asBigDecimal(riga[1]));
            dto.setPesoTotaleOriginale(asBigDecimal(riga[2]));
            dto.setResiduoTotale(asBigDecimal(riga[3]));
            result.add(dto);
        }
        return result;
    }

    // ------------------------------------------------------------------
    // RB-6: Percentuale utilizzo filamento
    // ------------------------------------------------------------------

    /**
     * Restituisce il dettaglio di percentuale di utilizzo per una bobina (RB-6).
     *
     * @param id id della bobina (non {@code null})
     * @return mappa con chiavi:
     *         <ul>
     *           <li>{@code id}, {@code nome}, {@code peso_originale}, {@code peso_residuo},</li>
     *           <li>{@code peso_consumato}, {@code percentuale_utilizzo}, {@code calcolo_coerente}</li>
     *         </ul>
     * @throws IllegalArgumentException se il filamento non esiste
     */
    @Transactional(readOnly = true)
    public Map<String, Object> ottieniPercentualeFilamento(Long id) {
        Objects.requireNonNull(id, "id non puo' essere null");

        Filamento filamento = filamentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Filamento id " + id + " non trovato"));

        BigDecimal pesoOriginale = filamento.getPesoOriginale();
        BigDecimal pesoResiduo = filamento.getPesoResiduo();
        BigDecimal pesoConsumato = filamento.getPesoConsumatoTotale();
        BigDecimal percentuale = filamento.getPercentualeUtilizzo();

        // Ricalcolo di coerenza: peso_consumato dovrebbe essere peso_originale - peso_residuo
        BigDecimal pesoConsumatoCalcolato = pesoOriginale.subtract(pesoResiduo).max(BigDecimal.ZERO);
        boolean consumoCoerente = pesoConsumatoCalcolato.compareTo(pesoConsumato) == 0;

        // Ricalcolo percentuale: (peso_consumato / peso_originale) * 100
        BigDecimal percentualeCalcolata = BigDecimal.ZERO;
        if (pesoOriginale != null && pesoOriginale.compareTo(BigDecimal.ZERO) > 0) {
            percentualeCalcolata = pesoConsumato
                    .divide(pesoOriginale, 6, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        boolean percentualeCoerente = percentualeCalcolata.compareTo(percentuale) == 0;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", filamento.getId());
        result.put("nome", filamento.getNome());
        result.put("peso_originale", pesoOriginale);
        result.put("peso_residuo", pesoResiduo);
        result.put("peso_consumato", pesoConsumato);
        result.put("percentuale_utilizzo", percentuale);
        result.put("calcolo_coerente", consumoCoerente && percentualeCoerente);
        return result;
    }

    // ------------------------------------------------------------------
    // Utilitŕ di conversione
    // ------------------------------------------------------------------

    private static Long asLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).longValue();
        return Long.valueOf(o.toString());
    }

    private static String asString(Object o) {
        if (o == null) return null;
        return o.toString();
    }

    private static BigDecimal asBigDecimal(Object o) {
        if (o == null) return null;
        return new BigDecimal(o.toString());
    }

    private static LocalDateTime asLocalDateTime(Object o) {
        if (o == null) return null;
        String s = asString(o).trim();
        return s.contains("T") ? LocalDateTime.parse(s) : LocalDate.parse(s).atStartOfDay();
    }
}
