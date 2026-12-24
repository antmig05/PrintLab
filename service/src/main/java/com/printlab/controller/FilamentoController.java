package com.printlab.controller;

import com.printlab.facade.PrintLabFacade;
import com.printlab.model.Filamento;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller per la gestione CRUD delle bobine di filamento (Task 7.3 - Fase 7).
 * <p>
 * Espone gli endpoint:
 * <ul>
 *   <li>{@code GET /filamenti} - elenco di tutte le bobine</li>
 *   <li>{@code GET /filamenti/{id}} - dettaglio di una bobina</li>
 *   <li>{@code POST /filamenti} - creazione di una nuova bobina</li>
 *   <li>{@code PUT /filamenti/{id}} - modifica di una bobina esistente</li>
 *   <li>{@code DELETE /filamenti/{id}} - eliminazione di una bobina</li>
 * </ul>
 * <p>
 * Delega la logica a {@link PrintLabFacade} e restituisce i codici HTTP previsti
 * da {@code API.md}: {@code 200} successo, {@code 400} errore di richiesta /
 * business rule, {@code 404} non trovato.
 *
 * @see PrintLabFacade#caricaFilamenti()
 * @see PrintLabFacade#trovaFilamentoPerId(Long)
 * @see PrintLabFacade#salvaFilamento(Filamento)
 * @see PrintLabFacade#aggiornaFilamento(Long, Filamento)
 * @see PrintLabFacade#eliminaBobina(Long)
 */
@RestController
@RequestMapping("/filamenti")
public class FilamentoController {

    private final PrintLabFacade facade;

    public FilamentoController(PrintLabFacade facade) {
        this.facade = facade;
    }

    // ------------------------------------------------------------------
    // GET /filamenti - elenco tutte le bobine
    // ------------------------------------------------------------------

    /**
     * Restituisce l'elenco di tutte le bobine di filamento registrate.
     *
     * @return lista di filamenti (mai {@code null}), codice {@code 200 OK}
     */
    @GetMapping
    public List<Filamento> listaFilamenti() {
        return facade.caricaFilamenti();
    }

    // ------------------------------------------------------------------
    // GET /filamenti/{id} - dettaglio una bobina
    // ------------------------------------------------------------------

    /**
     * Restituisce i dettagli di una specifica bobina di filamento.
     *
     * @param id id della bobina (path parameter)
     * @return il filamento trovato, codice {@code 200 OK};
     *         codice {@code 404 Not Found} se il filamento non esiste
     */
    @GetMapping("/{id}")
    public ResponseEntity<Filamento> dettaglioFilamento(@PathVariable Long id) {
        try {
            Filamento filamento = facade.trovaFilamentoPerId(id);
            return ResponseEntity.ok(filamento);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ------------------------------------------------------------------
    // POST /filamenti - creazione nuova bobina
    // ------------------------------------------------------------------

    /**
     * Registra una nuova bobina di filamento.
     * <p>
     * Applica validazione nome univoco (RF-1, RF-8) e soglia di allarme default 100g (RB-4).
     *
     * @param filamento filamento da creare (corpo JSON, non {@code null})
     * @return il filamento creato con id assegnato, codice {@code 200 OK};
     *         codice {@code 400 Bad Request} se nome gi&agrave; esistente o dati non validi
     */
    @PostMapping
    public ResponseEntity<Object> creaFilamento(@RequestBody Filamento filamento) {
        try {
            Filamento creato = facade.salvaFilamento(filamento);
            return ResponseEntity.ok(creato);
        } catch (IllegalArgumentException e) {
            Map<String, String> errore = new LinkedHashMap<>();
            errore.put("errore", e.getMessage());
            return ResponseEntity.badRequest().body(errore);
        }
    }

    // ------------------------------------------------------------------
    // PUT /filamenti/{id} - modifica bobina esistente
    // ------------------------------------------------------------------

    /**
     * Modifica una bobina di filamento esistente.
     * <p>
     * Applica validazione nome univoco (RF-1, RF-8).
     *
     * @param id        id della bobina da aggiornare (path parameter)
     * @param filamento filamento con i nuovi valori (corpo JSON, non {@code null})
     * @return il filamento aggiornato, codice {@code 200 OK};
     *         codice {@code 404 Not Found} se il filamento non esiste;
     *         codice {@code 400 Bad Request} se nome gi&agrave; esistente o dati non validi
     */
    @PutMapping("/{id}")
    public ResponseEntity<Object> aggiornaFilamento(@PathVariable Long id,
                                                    @RequestBody Filamento filamento) {
        try {
            Filamento aggiornato = facade.aggiornaFilamento(id, filamento);
            return ResponseEntity.ok(aggiornato);
        } catch (IllegalArgumentException e) {
            String messaggio = e.getMessage();
            if (messaggio != null && messaggio.contains("non trovato")) {
                return ResponseEntity.notFound().build();
            }
            Map<String, String> errore = new LinkedHashMap<>();
            errore.put("errore", messaggio);
            return ResponseEntity.badRequest().body(errore);
        }
    }

    // ------------------------------------------------------------------
    // DELETE /filamenti/{id} - eliminazione bobina
    // ------------------------------------------------------------------

    /**
     * Elimina una bobina di filamento esistente.
     * <p>
     * L'eliminazione &egrave; bloccata se il filamento risulta utilizzato in stampe
     * degli ultimi 30 giorni.
     *
     * @param id id della bobina da eliminare (path parameter)
     * @return {@code { "messaggio": "Bobina eliminata" }}, codice {@code 200 OK};
     *         codice {@code 400 Bad Request} se bloccato per stampe associate recenti;
     *         codice {@code 404 Not Found} se il filamento non esiste
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminaFilamento(@PathVariable Long id) {
        try {
            boolean eliminato = facade.eliminaBobina(id);
            if (!eliminato) {
                Map<String, String> errore = new LinkedHashMap<>();
                errore.put("errore",
                        "Non \u00e8 possibile eliminare la bobina: esistono stampe associate negli ultimi 30 giorni");
                return ResponseEntity.badRequest().body(errore);
            }
            Map<String, String> successo = new LinkedHashMap<>();
            successo.put("messaggio", "Bobina eliminata");
            return ResponseEntity.ok(successo);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
