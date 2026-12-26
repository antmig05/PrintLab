package com.printlab.service;

import com.printlab.facade.PrintLabFacade;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Inizializzazione automatica del database all'avvio del servizio Spring Boot
 * (Task 8.1 - Fase 8).
 * <p>
 * Implementa {@link CommandLineRunner} per eseguire l'inizializzazione automatica
 * subito dopo l'avvio dell'applicazione. Il comportamento segue la distinzione
 * RF-15 / Scenario 3.4:
 * <ul>
 *   <li>Se il database MySQL <b>NON ESISTE</b> o il database {@code Filamento} è
 *       <b>VUOTO</b> (nessun record): crea lo schema (tramite Hibernate {@code ddl-auto=update})
 *       e popola le tabelle da {@code data/initial-data.json}.</li>
 *   <li>Se il database esiste e <b>HA GIA' DATI</b>: viene lasciato invariato per
 *       proteggere le personalizzazioni utente.</li>
 * </ul>
 * <p>
 * Questa e' la modalita' <b>automatica</b> (avvio del servizio), distinta
 * dall'inizializzazione <b>manuale</b> del bottone "Inizializza DB"
 * ({@link PrintLabFacade#inizializzaDatabaseManuale()}) che cancella sempre tutto.
 *
 * @see PrintLabFacade#inizializzaDatabase()
 * @see PrintLabFacade#inizializzaDatabaseManuale()
 */
@Component
public class DatabaseInitializer implements CommandLineRunner {

    private final PrintLabFacade facade;

    public DatabaseInitializer(PrintLabFacade facade) {
        this.facade = facade;
    }

    @Override
    public void run(String... args) throws Exception {
        Map<String, Integer> result = facade.inizializzaDatabase();
        System.out.println("[DatabaseInitializer] Inizializzazione automatica completata: "
                + result.get("bobine") + " bobine, " + result.get("stampe") + " stampe.");
    }
}
