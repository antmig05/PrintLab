package com.printlab.controller;

import com.printlab.facade.PrintLabFacade;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller per l'inizializzazione <b>manuale</b> del database (Task 7.2 - Fase 7).
 * <p>
 * Espone {@code POST /inizializza} invocato dal pulsante "Inizializza DB" in S1.
 * Comportamento: cancella SEMPRE tutti i dati (tutte le tabelle: {@code Filamento},
 * {@code Stampa3D}, {@code StampaFilamento}) e li ricarica da
 * {@code data/initial-data.json}.
 * <p>
 * Diverso dall'inizializzazione automatica all'avvio (task 8.1, {@link
 * PrintLabFacade#inizializzaDatabase()}) che popola solo se il database non esiste
 * o è vuoto, lasciando invariato il database se già contiene dati.
 * <p>
 * Restituisce sempre {@code 200 OK} con corpo {@code {record:{bobine, stampe}}}.
 *
 * @see PrintLabFacade#inizializzaDatabaseManuale()
 */
@RestController
@RequestMapping("/inizializza")
public class InizializzaController {

    private final PrintLabFacade facade;

    public InizializzaController(PrintLabFacade facade) {
        this.facade = facade;
    }

    /**
     * Esegue l'inizializzazione MANUALE: reset completo del database e ricarica
     * dai dati iniziali.
     *
     * @return mappa con chiave {@code record} contenente {@code {bobine, stampe}}
     */
    @PostMapping
    public Map<String, Object> inizializza() {
        Map<String, Integer> result = facade.inizializzaDatabaseManuale();

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("bobine", result.get("bobine"));
        record.put("stampe", result.get("stampe"));
        record.put("associazioni", result.get("associazioni"));

        Map<String, Object> risposta = new LinkedHashMap<>();
        risposta.put("record", record);
        return risposta;
    }
}
