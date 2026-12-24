package com.printlab.controller;

import com.printlab.facade.PrintLabFacade;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller per l'endpoint di salute del servizio (Task 7.1 - Fase 7).
 * <p>
 * Espone {@code GET /health} che restituisce lo stato del servizio, il conteggio
 * dei record (bobine e stampe) e indica se la chiave API NVIDIA &egrave; configurata.
 * <p>
 * Delega la logica a {@link PrintLabFacade#getStatoSalute()}.
 *
 * @see PrintLabFacade#getStatoSalute()
 * @implNote Endpoint sempre disponibile, restituisce 200 OK anche se la chiave LLM
 *   non &egrave; configurata (llmConfigurato sar&agrave; false).
 */
@RestController
@RequestMapping("/health")
public class HealthController {

    private final PrintLabFacade facade;

    public HealthController(PrintLabFacade facade) {
        this.facade = facade;
    }

    /**
     * Restituisce lo stato di salute del servizio.
     *
     * @return mappa con chiavi {@code stato}, {@code record} ({@code bobine}, {@code stampe}),
     *         e {@code llmConfigurato}
     */
    @GetMapping
    public Map<String, Object> getSalute() {
        return facade.getStatoSalute();
    }
}
