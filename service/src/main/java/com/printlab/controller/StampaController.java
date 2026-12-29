package com.printlab.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.printlab.controller.dto.StampaCreazioneRequest;
import com.printlab.controller.dto.StampaFilamentoDettaglioDto;
import com.printlab.facade.PrintLabFacade;
import com.printlab.model.Stampa3D;
import com.printlab.model.enums.EsitoStampa;
import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;

/**
 * Controller per la gestione CRUD delle stampe 3D con filtri (Task 7.4 - Fase 7).
 * <p>
 * Espone gli endpoint:
 * <ul>
 *   <li>{@code GET /stampe} - elenco stampe con filtri opzionali (nome, esito, materiale, data_inizio, data_fine)</li>
 *   <li>{@code GET /stampe/{id}} - dettaglio di una stampa</li>
 *   <li>{@code POST /stampe} - registrazione nuova stampa con validazione catena (RB-1, RB-2, RB-3, RB-4)</li>
 * </ul>
 * <p>
 * Delega la logica a {@link PrintLabFacade} e restituisce i codici HTTP previsti
 * da {@code API.md}: {@code 200} successo, {@code 400} errore di richiesta,
 * {@code 404} non trovato, {@code 409} conflitto (RB-3), {@code 422} entità non
 * processabile (RB-2).
 *
 * @see PrintLabFacade#salvaStampa(Stampa3D, List)
 * @see PrintLabFacade#cercaStampe(String, EsitoStampa, String, LocalDateTime, LocalDateTime)
 * @see PrintLabFacade#trovaTuttiStampe()
 * @see PrintLabFacade#trovaStampaPerId(Long)
 */
@RestController
@RequestMapping("/stampe")
public class StampaController {

    private final PrintLabFacade facade;

    public StampaController(PrintLabFacade facade) {
        this.facade = facade;
    }

    // ------------------------------------------------------------------
    // GET /stampe - elenco con filtri opzionali (RF-10)
    // ------------------------------------------------------------------

    /**
     * Restituisce l'elenco di tutte le stampe 3D registrate, applicando filtri
     * opzionali se forniti.
     *
     * @param nome       filtro per nome contenente (case-insensitive, opzionale)
     * @param esito      filtro per esito esatto (opzionale, etichetta es. "Successo")
     * @param materiale  filtro per materiale usato (opzionale, es. "PLA")
     * @param dataInizio filtro data creazione >= (opzionale, ISO 8601)
     * @param dataFine   filtro data creazione <= (opzionale, ISO 8601)
     * @return lista di stampe corrispondenti ai filtri, codice {@code 200 OK}
     */
    @GetMapping
    public ResponseEntity<?> listaStampe(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String esito,
            @RequestParam(required = false) String materiale,
            @RequestParam(name = "data_inizio", required = false) String dataInizio,
            @RequestParam(name = "data_fine", required = false) String dataFine) {

        EsitoStampa esitoEnum;
        try {
            esitoEnum = esito != null ? EsitoStampa.daEtichetta(esito) : null;
        } catch (IllegalArgumentException e) {
            return rispostaErrore("Esito non valido: " + esito);
        }

        LocalDateTime inizio;
        try {
            inizio = dataInizio != null ? parseDataIntervallo(dataInizio, false) : null;
        } catch (IllegalArgumentException e) {
            return rispostaErrore("data_inizio non valida: " + dataInizio);
        }

        LocalDateTime fine;
        try {
            fine = dataFine != null ? parseDataIntervallo(dataFine, true) : null;
        } catch (IllegalArgumentException e) {
            return rispostaErrore("data_fine non valida: " + dataFine);
        }

        return ResponseEntity.ok(facade.cercaStampe(nome, esitoEnum, materiale, inizio, fine));
    }

    /**
     * Costruisce una risposta {@code 400 Bad Request} con corpo {@code {"errore": "..."}}.
     */
    private ResponseEntity<Object> rispostaErrore(String messaggio) {
        Map<String, String> errore = new LinkedHashMap<>();
        errore.put("errore", messaggio);
        return ResponseEntity.badRequest().body(errore);
    }

    /**
     * Parsa una data-filtro accettando sia il formato ISO-8601 completo
     * (es. {@code 2026-12-01T10:30:00}) sia il formato solo-data
     * {@code YYYY-MM-DD}. Per il solo-data, {@code data_inizio} diventa
     * {@code atStartOfDay()} mentre {@code data_fine} diventa
     * {@code atTime(23, 59, 59)}.
     *
     * @param valore       stringa data da parsare (non {@code null})
     * @param fineGiornata se {@code true}, applica l'orario di fine giornata
     * @return il {@link LocalDateTime} corrispondente
     * @throws IllegalArgumentException se il formato non e' riconosciuto
     */
    private LocalDateTime parseDataIntervallo(String valore, boolean fineGiornata) {
        try {
            return LocalDateTime.parse(valore);
        } catch (DateTimeParseException e) {
            // Accetta anche il formato solo-data YYYY-MM-DD
            try {
                LocalDate soloData = LocalDate.parse(valore);
                return fineGiornata ? soloData.atTime(23, 59, 59) : soloData.atStartOfDay();
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("Formato data non riconosciuto: " + valore);
            }
        }
    }

    // ------------------------------------------------------------------
    // GET /stampe/{id} - dettaglio stampa
    // ------------------------------------------------------------------

    /**
     * Restituisce i dettagli di una specifica stampa 3D, incluse le associazioni
     * ai filamenti utilizzati.
     *
     * @param id id della stampa (path parameter)
     * @return la stampa trovata, codice {@code 200 OK};
     *         codice {@code 404 Not Found} se la stampa non esiste
     */
    @GetMapping("/{id}")
    public ResponseEntity<Stampa3D> dettaglioStampa(@PathVariable Long id) {
        try {
            Stampa3D stampa = facade.trovaStampaPerId(id);
            return ResponseEntity.ok(stampa);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ------------------------------------------------------------------
    // GET /stampe/{id}/filamenti - bobine usate da una stampa
    // ------------------------------------------------------------------

    /**
     * Restituisce le bobine di filamento utilizzate da una specifica stampa 3D.
     *
     * @param id id della stampa (path parameter)
     * @return elenco di {@link StampaFilamentoDettaglioDto}, codice {@code 200 OK};
     *         codice {@code 404 Not Found} se la stampa non esiste
     */
    @GetMapping("/{id}/filamenti")
    public ResponseEntity<List<StampaFilamentoDettaglioDto>> filamentiPerStampa(@PathVariable Long id) {
        try {
            List<StampaFilamentoDettaglioDto> filamenti = facade.trovaFilamentiPerStampa(id);
            return ResponseEntity.ok(filamenti);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ------------------------------------------------------------------
    // GET /stampe/filamenti - bobine usate da tutte le stampe (mappa)
    // ------------------------------------------------------------------

    /**
     * Restituisce una mappa che associa a ogni ID stampa l'elenco delle bobine
     * utilizzate. Usato dalla UI per caricare lo storico in una singola richiesta.
     *
     * @return mappa {@code idStampa -> lista di StampaFilamentoDettaglioDto},
     *         codice {@code 200 OK}
     */
    @GetMapping("/filamenti")
    public ResponseEntity<Map<Long, List<StampaFilamentoDettaglioDto>>> filamentiPerTutteLeStampe() {
        Map<Long, List<StampaFilamentoDettaglioDto>> result = facade.trovaFilamentiPerTutteLeStampe();
        return ResponseEntity.ok(result);
    }

    // ------------------------------------------------------------------
    // POST /stampe - registrazione nuova stampa
    // ------------------------------------------------------------------

    /**
     * Registra una nuova stampa 3D associando una o più bobine di filamento.
     * <p>
     * Esegue la catena di validazione delle regole di business (RB-1, RB-2,
     * RB-3, RB-4) prima di persistere. In caso di fallimento:
     * <ul>
     *   <li>{@code 422} se il peso consumato eccede il residuo disponibile (RB-2)</li>
     *   <li>{@code 409} se la somma pesi eccede il peso totale bobine (RB-3)</li>
     * </ul>
     *
     * @param richiesta stampa da registrare (corpo JSON, non {@code null})
     * @return la stampa salvata con id assegnato e consumo totale calcolato, codice {@code 200 OK};
     *         codice {@code 400 Bad Request} per dati di input non validi;
     *         codice {@code 422 Unprocessable Entity} per violazione RB-2;
     *         codice {@code 409 Conflict} per violazione RB-3
     */
    @PostMapping
    public ResponseEntity<Object> registraStampa(@RequestBody StampaCreazioneRequest richiesta) {
        try {
            Stampa3D stampa = mappaSuStampa(richiesta);
            List<ValidationContext.FilamentoConsumo> consumi = mappaConsumi(richiesta);

            Stampa3D salvata = facade.salvaStampa(stampa, consumi);
            return ResponseEntity.ok(salvata);
        } catch (ValidationException e) {
            Map<String, Object> errore = new LinkedHashMap<>();
            errore.put("errore", e.getMessage());
            errore.put("codice_regola", e.getCodiceRegola());
            return ResponseEntity.status(e.getHttpStatus()).body(errore);
        } catch (IllegalArgumentException e) {
            Map<String, String> errore = new LinkedHashMap<>();
            errore.put("errore", e.getMessage());
            return ResponseEntity.badRequest().body(errore);
        }
    }

    // ------------------------------------------------------------------
    // Mapping request → entità di dominio
    // ------------------------------------------------------------------

    private Stampa3D mappaSuStampa(StampaCreazioneRequest richiesta) {
        if (richiesta.getNome() == null || richiesta.getNome().isBlank()) {
            throw new IllegalArgumentException("Il nome della stampa è obbligatorio");
        }
        if (richiesta.getEsito() == null || richiesta.getEsito().isBlank()) {
            throw new IllegalArgumentException("L'esito di stampa è obbligatorio");
        }

        EsitoStampa esito = EsitoStampa.daEtichetta(richiesta.getEsito());

        return new Stampa3D(
                null,
                richiesta.getNome(),
                esito,
                richiesta.getDescrizione(),
                null, // dataCreazione impostata da @PrePersist o dal service
                null, // problemaComune non gestito nella creazione
                null, // llmDiagnosisJson vuoto alla creazione
                BigDecimal.ZERO // consumoTotaleFilamento ricalcolato dal service prima del salvataggio
        );
    }

    private List<ValidationContext.FilamentoConsumo> mappaConsumi(StampaCreazioneRequest richiesta) {
        if (richiesta.getFilamenti() == null || richiesta.getFilamenti().isEmpty()) {
            throw new IllegalArgumentException("Almeno un filamento è obbligatorio per registrare una stampa");
        }

        return richiesta.getFilamenti().stream()
                .map(f -> new ValidationContext.FilamentoConsumo(
                        f.getId_filamento(),
                        f.getPeso_consumato()
                ))
                .collect(Collectors.toList());
    }
}
