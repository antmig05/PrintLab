package com.printlab.controller;

import com.printlab.controller.dto.DiagnosisApiRequest;
import com.printlab.facade.PrintLabFacade;
import com.printlab.llm.dto.DiagnosisResponse;
import com.printlab.llm.LlmDiagnosisService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller per la diagnosi LLM (Task 7.7 - Fase 7).
 * <p>
 * Espone {@code POST /api/diagnosis} che accetta {@code {id_stampa, problema_comune}},
 * invoca {@link LlmDiagnosisService} e restituisce la diagnosi strutturata
 * oppure un errore amichevole (RF-7).
 * <p>
 * Se la chiave API NVIDIA non &egrave; configurata, restituisce {@code 500 Internal
 * Server Error} con corpo {@code { "errore": "..." }} come specificato in
 * {@code API.md}.
 *
 * @see LlmDiagnosisService#eseguiDiagnosi(Long, String)
 * @see PrintLabFacade#isLlmConfigurato()
 */
@RestController
@RequestMapping("/api/diagnosis")
public class DiagnosisController {

    private final LlmDiagnosisService llmDiagnosisService;
    private final PrintLabFacade facade;

    public DiagnosisController(LlmDiagnosisService llmDiagnosisService,
                               PrintLabFacade facade) {
        this.llmDiagnosisService = llmDiagnosisService;
        this.facade = facade;
    }

    /**
     * Esegue la diagnosi LLM per una stampa 3D.
     *
     * @param richiesta richiesta di diagnosi con {@code id_stampa} e {@code problema_comune}
     * @return {@code 200 OK} con la {@link DiagnosisResponse} strutturata;
     *         {@code 500 Internal Server Error} se LLM non configurato
     */
    @PostMapping
    public ResponseEntity<Object> diagnosi(@RequestBody DiagnosisApiRequest richiesta) {
        // Validazione input: richiesta e id_stampa obbligatori (400 se mancanti)
        if (richiesta == null || richiesta.getStampaId() == null) {
            Map<String, String> errore = new LinkedHashMap<>();
            errore.put("errore", "Id stampa obbligatorio.");
            return ResponseEntity.badRequest().body(errore);
        }

        // Verifica esistenza della stampa (404 se non trovata)
        try {
            facade.trovaStampaPerId(richiesta.getStampaId());
        } catch (IllegalArgumentException e) {
            Map<String, String> errore = new LinkedHashMap<>();
            errore.put("errore", "Stampa id " + richiesta.getStampaId() + " non trovata.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errore);
        }

        // Verifica configurazione LLM NVIDIA
        if (!facade.isLlmConfigurato()) {
            Map<String, String> errore = new LinkedHashMap<>();
            errore.put("errore",
                    "Servizio di diagnosi non configurato. Impostare la chiave API NVIDIA nel file di configurazione.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errore);
        }

        try {
            DiagnosisResponse risposta = llmDiagnosisService.eseguiDiagnosi(
                    richiesta.getStampaId(),
                    richiesta.getProblemaComune()
            );
            return ResponseEntity.ok(risposta);
        } catch (Exception e) {
            Map<String, String> errore = new LinkedHashMap<>();
            errore.put("errore",
                    "Errore durante la generazione della diagnosi: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errore);
        }
    }
}
