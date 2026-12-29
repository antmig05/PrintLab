package com.printlab.controller;

import com.printlab.facade.PrintLabFacade;
import com.printlab.repository.StampaRepository;
import com.printlab.service.ServiceApplication;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test di integrazione API REST senza chiave API NVIDIA configurata (Fase 10, task 10.3).
 * <p>
 * {@code llm.api-key} e' impostato a stringa vuota, quindi:
 * <ul>
 *   <li>{@code GET /health} restituisce 200 con {@code llmConfigurato == false};</li>
 *   <li>{@code POST /api/diagnosis} restituisce 500 con errore amichevole (RF-7)
 *       senza chiamare il modello LLM reale.</li>
 * </ul>
 * Nessuna connessione all'API NVIDIA LLM reale.
 */
@SpringBootTest(classes = ServiceApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = "llm.api-key=")
class HealthSenzaChiaveApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PrintLabFacade printLabFacade;

    @Autowired
    private StampaRepository stampaRepository;

    @BeforeEach
    void resetDb() {
        printLabFacade.inizializzaDatabaseManuale();
    }

    private Long stampaId(String nome) {
        return stampaRepository.findByNomeIgnoreCase(nome)
                .orElseThrow(() -> new IllegalArgumentException("Stampa non trovata: " + nome)).getId();
    }

    private static JsonObject corpo(MvcResult result) throws java.io.UnsupportedEncodingException {
        return JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonObject();
    }

    @Test
    void rf16_healthSenzaChiaveApiRestituisce200ELlmConfiguratoFalse() throws Exception {
        MvcResult result = mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andReturn();

        JsonObject json = corpo(result);
        assertEquals("ok", json.get("stato").getAsString());
        assertFalse(json.get("llmConfigurato").getAsBoolean());
    }

    @Test
    void rf7_diagnosisSenzaChiaveApiRestituisce500ConErroreAmichevole() throws Exception {
        // ID reale di "Vaso geometrico": supera il controllo di esistenza (404)
        // e falle sul controllo chiave API configurata (500).
        Long stampaId = stampaId("Vaso geometrico");

        MvcResult result = mockMvc.perform(post("/api/diagnosis")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "id_stampa": %d,
                              "problema_comune": "Warping"
                            }
                            """.formatted(stampaId)))
                .andExpect(status().isInternalServerError())
                .andReturn();

        assertTrue(corpo(result).has("errore"));
        assertFalse(corpo(result).get("errore").isJsonNull());
    }
}
