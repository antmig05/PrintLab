package com.printlab.controller;

import com.printlab.facade.PrintLabFacade;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller per la percentuale di utilizzo di una bobina (Task 7.6 - Fase 7).
 * <p>
 * Espone {@code GET /filamenti/{id}/percentuale} che calcola e restituisce la
 * percentuale di utilizzo e il peso consumato per una specifica bobina (RB-6),
 * con il campo {@code calcolo_coerente} per verificare la coerenza dei dati.
 * <p>
 * Delega la logica a {@link PrintLabFacade#ottieniPercentualeFilamento(Long)}.
 *
 * @see PrintLabFacade#ottieniPercentualeFilamento(Long)
 */
@RestController
@RequestMapping("/filamenti/{id}/percentuale")
public class PercentualeFilamentoController {

    private final PrintLabFacade facade;

    public PercentualeFilamentoController(PrintLabFacade facade) {
        this.facade = facade;
    }

    /**
     * Restituisce i calcoli di percentuale di utilizzo per una specifica bobina.
     *
     * @param id id della bobina (path parameter)
     * @return mappa con chiavi {@code id}, {@code nome}, {@code peso_originale},
     *         {@code peso_residuo}, {@code peso_consumato}, {@code percentuale_utilizzo},
     *         {@code calcolo_coerente}, codice {@code 200 OK};
     *         codice {@code 404 Not Found} se il filamento non esiste
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getPercentuale(@PathVariable Long id) {
        try {
            Map<String, Object> risultato = facade.ottieniPercentualeFilamento(id);
            return ResponseEntity.ok(risultato);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
