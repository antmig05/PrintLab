package com.printlab.controller;

import com.printlab.facade.PrintLabFacade;
import com.printlab.llm.client.NvidiaLlmClient;
import com.printlab.repository.FilamentoRepository;
import com.printlab.repository.StampaRepository;
import com.printlab.service.ServiceApplication;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test di integrazione API REST con {@link MockMvc} (Fase 10, task 10.3).
 * <p>
 * Esegue chiamate HTTP vere contro i controller Spring MVC su database H2 in memoria.
 * {@link NvidiaLlmClient} e' mockato: nessuna connessione all'API NVIDIA LLM reale.
 * Gli ID di filamenti e stampe vengono recuperati per nome tramite i repository,
 * mai hardcodati, perché la sequenza IDENTITY di H2 e' imprevedibile.
 * <p>
 * Copre: RF-16 health, RF-15 inizializza, RF-1/RF-2/RF-8 CRUD filamenti,
 * RF-9 eliminazione filamento, RF-3/RF-4/RF-10 stampe e filtri, RB-2 (422),
 * JSON malformato (GestoreErrori), RB-5 consumo materiale, RB-6 percentuale,
 * RF-6/CA5-3 diagnosi con LLM mockato.
 */
@SpringBootTest(classes = ServiceApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = "llm.api-key=chiave-di-test")
class ApiTest {

    private static final long ID_INESISTENTE = 99999L;

    private static final String JSON_PETG_VALIDO = """
        {
          "problema": "Warping",
          "gravita": "Media",
          "cause_possibili": ["Piatto non livellato", "Aderenza insufficiente"],
          "soluzione": "Migliorare l'adesione del primo strato",
          "azioni_consigliate": ["Pulire il piatto con alcool isopropilico", "Usare brim"],
          "parametri_raccomandati": {
            "temperatura_ugello": "240°C",
            "temperatura_piatto": "80°C",
            "velocita_stampa": "50 mm/s",
            "raffreddamento": "30%",
            "adesione_piatto": "Brim"
          }
        }
        """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PrintLabFacade printLabFacade;

    @Autowired
    private FilamentoRepository filamentoRepository;

    @Autowired
    private StampaRepository stampaRepository;

    @MockitoBean
    private NvidiaLlmClient nvidiaLlmClient;

    @BeforeEach
    void resetDb() {
        // Ogni test parte dai dati iniziali (modalita manuale = reset completo)
        printLabFacade.inizializzaDatabaseManuale();
    }

    // ------------------------------------------------------------
    // Helper: recupero ID per nome (mai hardcodati) e parsing JSON
    // ------------------------------------------------------------

    private Long filamentoId(String nome) {
        return filamentoRepository.findByNomeIgnoreCase(nome)
                .orElseThrow(() -> new IllegalArgumentException("Filamento non trovato: " + nome)).getId();
    }

    private Long stampaId(String nome) {
        return stampaRepository.findByNomeIgnoreCase(nome)
                .orElseThrow(() -> new IllegalArgumentException("Stampa non trovata: " + nome)).getId();
    }

    private static JsonObject corpo(MvcResult result) throws java.io.UnsupportedEncodingException {
        String body = result.getResponse().getContentAsString();
        return JsonParser.parseString(body).getAsJsonObject();
    }

    private static void assertDecimale(BigDecimal atteso, BigDecimal effettivo) {
        assertNotNull(effettivo);
        assertEquals(0, effettivo.compareTo(atteso));
    }

    // ------------------------------------------------------------
    // RF-16: GET /health
    // ------------------------------------------------------------

    @Test
    void rf16_healthConChiaveApiRestituisce200ELlmConfiguratoTrue() throws Exception {
        MvcResult result = mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andReturn();

        JsonObject json = corpo(result);
        assertEquals("ok", json.get("stato").getAsString());
        assertTrue(json.get("llmConfigurato").getAsBoolean());

        JsonObject record = json.getAsJsonObject("record");
        assertEquals(13, record.get("bobine").getAsInt());
        assertEquals(12, record.get("stampe").getAsInt());
        assertEquals(25, record.get("associazioni").getAsInt());
    }

    // ------------------------------------------------------------
    // RF-15: POST /inizializza
    // ------------------------------------------------------------

    @Test
    void rf15_inizializzaRestituisce200ConRecord() throws Exception {
        MvcResult result = mockMvc.perform(post("/inizializza"))
                .andExpect(status().isOk())
                .andReturn();

        JsonObject json = corpo(result);
        JsonObject record = json.getAsJsonObject("record");
        assertEquals(13, record.get("bobine").getAsInt());
        assertEquals(12, record.get("stampe").getAsInt());
        assertEquals(25, record.get("associazioni").getAsInt());
    }

    // ------------------------------------------------------------
    // RF-1, RF-2, RF-8: CRUD filamenti
    // ------------------------------------------------------------

    @Test
    void rf1_rf2_rf8_filamentiCrud200_400_404() throws Exception {
        // GET /filamenti -> 13 elementi
        MvcResult result = mockMvc.perform(get("/filamenti"))
                .andExpect(status().isOk())
                .andReturn();
        JsonArray lista = JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonArray();
        assertEquals(13, lista.size());

        Long idPlaBianco = filamentoId("PLA Bianco");

        // GET /filamenti/{id} -> 200
        mockMvc.perform(get("/filamenti/{id}", idPlaBianco))
                .andExpect(status().isOk());

        // GET /filamenti/99999 -> 404
        mockMvc.perform(get("/filamenti/{id}", ID_INESISTENTE))
                .andExpect(status().isNotFound());

        // POST /filamenti valido -> 200, campi camelCase nella risposta
        String nuovoFilamentoJson = """
            {
              "nome": "PLA Nuova Prova",
              "marca": "eSun",
              "colore": "Bianco",
              "materiale": "PLA",
              "pesoOriginale": 1000,
              "pesoResiduo": 900
            }
            """;
        MvcResult creato = mockMvc.perform(post("/filamenti")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuovoFilamentoJson))
                .andExpect(status().isOk())
                .andReturn();
        JsonObject jsonCreato = corpo(creato);
        assertEquals("PLA Nuova Prova", jsonCreato.get("nome").getAsString());
        assertEquals("PLA", jsonCreato.get("materiale").getAsString());
        assertFalse(jsonCreato.get("id").isJsonNull());
        assertDecimale(new BigDecimal("1000"), jsonCreato.get("pesoOriginale").getAsBigDecimal());

        // POST /filamenti nome duplicato -> 400 con $.errore
        MvcResult duplicato = mockMvc.perform(post("/filamenti")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "nome": "PLA Bianco",
                              "marca": "eSun",
                              "colore": "Bianco",
                              "materiale": "PLA",
                              "pesoOriginale": 500,
                              "pesoResiduo": 500
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertTrue(corpo(duplicato).has("errore"));

        // POST /filamenti peso <= 0 -> 400 con $.errore
        MvcResult pesoZero = mockMvc.perform(post("/filamenti")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "nome": "PLA Peso Zero",
                              "marca": "eSun",
                              "colore": "Bianco",
                              "materiale": "PLA",
                              "pesoOriginale": 0,
                              "pesoResiduo": 0
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertTrue(corpo(pesoZero).has("errore"));

        // PUT /filamenti/{id} -> 200 modifica
        String aggiornaJson = """
            {
              "nome": "PLA Bianco Modificato",
              "marca": "eSun",
              "colore": "Bianco",
              "materiale": "PLA",
              "pesoOriginale": 1000,
              "pesoResiduo": 610,
              "sogliaAllarme": 50
            }
            """;
        MvcResult aggiornato = mockMvc.perform(put("/filamenti/{id}", idPlaBianco)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aggiornaJson))
                .andExpect(status().isOk())
                .andReturn();
        JsonObject jsonAggiornato = corpo(aggiornato);
        assertEquals("PLA Bianco Modificato", jsonAggiornato.get("nome").getAsString());
        assertDecimale(new BigDecimal("50"), jsonAggiornato.get("sogliaAllarme").getAsBigDecimal());

        // PUT /filamenti/99999 -> 404
        mockMvc.perform(put("/filamenti/{id}", ID_INESISTENTE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aggiornaJson))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------
    // RF-9: DELETE /filamenti/{id}
    // ------------------------------------------------------------

    @Test
    void rf9_eliminaFilamento200_400_404() throws Exception {
        Long idPetgNero = filamentoId("PETG Nero"); // usata solo in stampe del marzo 2026 (> 30 giorni fa)

        // DELETE bobina senza stampe recenti -> 200
        MvcResult eliminato = mockMvc.perform(delete("/filamenti/{id}", idPetgNero))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(corpo(eliminato).has("messaggio"));

        // Crea una stampa "ora" che usa "PLA Bianco" (residuo 610, consumo 10 -> OK)
        Long idPlaBianco = filamentoId("PLA Bianco");
        String stampaRecenteJson = """
            {
              "nome": "Stampa Per Eliminazione Bloccata",
              "esito": "Successo",
              "descrizione": "prova eliminazione recente",
              "filamenti": [
                { "id_filamento": %d, "peso_consumato": 10 }
              ]
            }
            """.formatted(idPlaBianco);
        mockMvc.perform(post("/stampe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stampaRecenteJson))
                .andExpect(status().isOk());

        // DELETE bobina usata in una stampa appena creata -> 400 con $.errore
        MvcResult bloccato = mockMvc.perform(delete("/filamenti/{id}", idPlaBianco))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertTrue(corpo(bloccato).has("errore"));

        // DELETE /filamenti/99999 -> 404
        mockMvc.perform(delete("/filamenti/{id}", ID_INESISTENTE))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------
    // RF-3, RF-4, RF-10: CRUD stampe e filtri
    // ------------------------------------------------------------

    @Test
    void rf3_rf4_rf10_stampeCrudEFiltri() throws Exception {
        // GET /stampe -> 12 elementi
        MvcResult result = mockMvc.perform(get("/stampe"))
                .andExpect(status().isOk())
                .andReturn();
        JsonArray stampe = JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonArray();
        assertEquals(12, stampe.size());

        // GET /stampe?nome=Supporto&esito=Successo&materiale=PLA -> 200 filtrato
        result = mockMvc.perform(get("/stampe")
                        .param("nome", "Supporto")
                        .param("esito", "Successo")
                        .param("materiale", "PLA"))
                .andExpect(status().isOk())
                .andReturn();
        JsonArray filtrate = JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonArray();
        assertTrue(filtrate.size() >= 1);
        for (JsonElement stampa : filtrate) {
            assertTrue(stampa.getAsJsonObject().get("nome").getAsString().toLowerCase().contains("supporto"));
        }

        // GET /stampe?data_inizio=2026-03-15&data_fine=2026-03-26 -> 200, 12 elementi
        result = mockMvc.perform(get("/stampe")
                        .param("data_inizio", "2026-03-15")
                        .param("data_fine", "2026-03-26"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(12, JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonArray().size());

        // GET /stampe?esito=Invalido -> 400 $.errore
        result = mockMvc.perform(get("/stampe").param("esito", "Invalido"))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertTrue(corpo(result).has("errore"));

        // GET /stampe/{id} -> 200 e 404
        Long idStampa = stampaId("Supporto telefono");
        mockMvc.perform(get("/stampe/{id}", idStampa))
                .andExpect(status().isOk());
        mockMvc.perform(get("/stampe/{id}", ID_INESISTENTE))
                .andExpect(status().isNotFound());

        // POST /stampe multi-bobina valida -> 200 con aggiornamento residuo
        Long idPlaBianco = filamentoId("PLA Bianco"); // residuo 610
        Long idPlaNero = filamentoId("PLA Nero");     // residuo 910
        String nuovaStampaJson = """
            {
              "nome": "Nuova Stampa Test",
              "esito": "Successo",
              "descrizione": "stampa multi-bobina di prova",
              "filamenti": [
                { "id_filamento": %d, "peso_consumato": 100 },
                { "id_filamento": %d, "peso_consumato": 50 }
              ]
            }
            """.formatted(idPlaBianco, idPlaNero);
        result = mockMvc.perform(post("/stampe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuovaStampaJson))
                .andExpect(status().isOk())
                .andReturn();
        JsonObject jsonStampa = corpo(result);
        assertNotNull(jsonStampa.get("id"));
        assertDecimale(new BigDecimal("150"), jsonStampa.get("consumoTotaleFilamento").getAsBigDecimal());

        // Il residuo di PLA Bianco deve essere aggiornato (610 - 100 = 510)
        result = mockMvc.perform(get("/filamenti/{id}", idPlaBianco))
                .andExpect(status().isOk())
                .andReturn();
        assertDecimale(new BigDecimal("510"), corpo(result).get("pesoResiduo").getAsBigDecimal());
    }

    // ------------------------------------------------------------
    // RB-2: POST /stampe consumo oltre residuo -> 422
    // ------------------------------------------------------------

    @Test
    void rb2_postStampeConsumoOltreResiduo422() throws Exception {
        Long idPlaBianco = filamentoId("PLA Bianco"); // residuo 610, richiesti 700 -> violazione RB-2
        String stampaJson = """
            {
              "nome": "Stampa Consumo Eccessivo",
              "esito": "Fallimento",
              "descrizione": "consumo oltre residuo disponibile",
              "filamenti": [
                { "id_filamento": %d, "peso_consumato": 700 }
              ]
            }
            """.formatted(idPlaBianco);
        MvcResult result = mockMvc.perform(post("/stampe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stampaJson))
                .andExpect(status().isUnprocessableEntity())
                .andReturn();

        JsonObject json = corpo(result);
        assertEquals("RB-2", json.get("codice_regola").getAsString());
        assertTrue(json.has("errore"));
        assertFalse(json.get("errore").isJsonNull());
    }

    // ------------------------------------------------------------
    // JSON malformato -> 400 con $.errore (GestoreErrori)
    // ------------------------------------------------------------

    @Test
    void jsonMalformatoRestituisce400ConErrore() throws Exception {
        MvcResult result = mockMvc.perform(post("/filamenti")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"nome\": "))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertTrue(corpo(result).has("errore"));
    }

    // ------------------------------------------------------------
    // RB-5: GET /consumo-materiale
    // ------------------------------------------------------------

    @Test
    void rb5_consumoMaterialeRestituisce200ConAggregazione() throws Exception {
        MvcResult result = mockMvc.perform(get("/consumo-materiale"))
                .andExpect(status().isOk())
                .andReturn();
        JsonArray array = JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonArray();
        assertFalse(array.isEmpty());
        for (JsonElement elemento : array) {
            JsonObject dto = elemento.getAsJsonObject();
            assertTrue(dto.has("materiale"));
            assertTrue(dto.has("consumoTotale"));
            assertTrue(dto.has("pesoTotaleOriginale"));
            assertTrue(dto.has("residuoTotale"));
        }
    }

    // ------------------------------------------------------------
    // RB-6: GET /filamenti/{id}/percentuale
    // ------------------------------------------------------------

    @Test
    void rb6_percentualeFilamentoRestituisce200E404() throws Exception {
        Long idPlaBianco = filamentoId("PLA Bianco"); // 1000 / 610 / 390 / 39%, calcolo coerente

        MvcResult result = mockMvc.perform(get("/filamenti/{id}/percentuale", idPlaBianco))
                .andExpect(status().isOk())
                .andReturn();
        JsonObject json = corpo(result);
        assertEquals(idPlaBianco, json.get("id").getAsLong());
        assertEquals("PLA Bianco", json.get("nome").getAsString());
        assertTrue(json.get("calcolo_coerente").getAsBoolean());

        // GET /filamenti/99999/percentuale -> 404
        mockMvc.perform(get("/filamenti/{id}/percentuale", ID_INESISTENTE))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------
    // Nuovi endpoint: bobine usate per stampa
    // ------------------------------------------------------------

    @Test
    void filamentiPerStampa200E404() throws Exception {
        Long idStampa = stampaId("Vaso geometrico"); // stampa id 3, usa 3 bobine PETG

        // GET /stampe/{id}/filamenti -> 200 con elenco non vuoto
        MvcResult result = mockMvc.perform(get("/stampe/{id}/filamenti", idStampa))
                .andExpect(status().isOk())
                .andReturn();
        JsonArray array = JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonArray();
        assertFalse(array.isEmpty(), "l'elenco delle bobine non deve essere vuoto");
        assertEquals(3, array.size(), "Vaso geometrico usa 3 bobine");
        for (JsonElement elemento : array) {
            JsonObject dto = elemento.getAsJsonObject();
            assertTrue(dto.has("idFilamento"), "deve contenere idFilamento");
            assertTrue(dto.has("nomeFilamento"), "deve contenere nomeFilamento");
            assertTrue(dto.has("materiale"), "deve contenere materiale");
            assertTrue(dto.has("pesoConsumato"), "deve contenere pesoConsumato");
            assertFalse(dto.get("idFilamento").isJsonNull());
            assertFalse(dto.get("nomeFilamento").isJsonNull());
            assertFalse(dto.get("materiale").isJsonNull());
            assertFalse(dto.get("pesoConsumato").isJsonNull());
        }

        // GET /stampe/99999/filamenti -> 404
        mockMvc.perform(get("/stampe/{id}/filamenti", ID_INESISTENTE))
                .andExpect(status().isNotFound());
    }

    @Test
    void filamentiPerTutteLeStampe200ConMappa() throws Exception {
        Long idVasoGeometrico = stampaId("Vaso geometrico");

        // GET /stampe/filamenti -> 200 con mappa
        MvcResult result = mockMvc.perform(get("/stampe/filamenti"))
                .andExpect(status().isOk())
                .andReturn();
        JsonObject mappa = JsonParser.parseString(result.getResponse().getContentAsString()).getAsJsonObject();
        assertTrue(mappa.has(String.valueOf(idVasoGeometrico)),
                "la mappa deve contenere la chiave per Vaso geometrico: " + mappa);
        JsonArray filamentiVaso = mappa.getAsJsonArray(String.valueOf(idVasoGeometrico));
        assertNotNull(filamentiVaso);
        assertEquals(3, filamentiVaso.size(), "Vaso geometrico deve avere 3 filamenti associati");
    }

    // ------------------------------------------------------------
    // RF-6 / CA5-3: POST /api/diagnosis con LLM mockato
    // ------------------------------------------------------------

    @Test
    void rf6_ca5_3_diagnosisConMockLlm200_400_404() throws Exception {
        Long stampaId = stampaId("Vaso geometrico"); // stampa con bobine PETG

        when(nvidiaLlmClient.generaDiagnosi(anyString())).thenReturn(JSON_PETG_VALIDO);

        // POST /api/diagnosis su "Vaso geometrico" -> 200 con campi strutturati
        MvcResult result = mockMvc.perform(post("/api/diagnosis")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "id_stampa": %d,
                              "problema_comune": "Warping"
                            }
                            """.formatted(stampaId)))
                .andExpect(status().isOk())
                .andReturn();
        JsonObject json = corpo(result);
        assertEquals("Warping", json.get("problema").getAsString());
        assertTrue(json.has("gravita") && !json.get("gravita").isJsonNull());
        assertTrue(json.has("cause_possibili") && !json.get("cause_possibili").isJsonNull());
        assertTrue(json.has("soluzione") && !json.get("soluzione").isJsonNull());
        assertTrue(json.has("azioni_consigliate") && !json.get("azioni_consigliate").isJsonNull());
        JsonObject parametri = json.getAsJsonObject("parametri_raccomandati");
        assertTrue(parametri.has("temperatura_ugello") && !parametri.get("temperatura_ugello").isJsonNull());
        assertEquals("240°C", parametri.get("temperatura_ugello").getAsString());

        // POST /api/diagnosis senza id_stampa -> 400 $.errore
        MvcResult senzaId = mockMvc.perform(post("/api/diagnosis")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "problema_comune": "Warping"
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertTrue(corpo(senzaId).has("errore"));

        // POST /api/diagnosis con id_stampa inesistente -> 404 $.errore
        MvcResult inesistente = mockMvc.perform(post("/api/diagnosis")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "id_stampa": 99999,
                              "problema_comune": "Warping"
                            }
                            """))
                .andExpect(status().isNotFound())
                .andReturn();
        assertTrue(corpo(inesistente).has("errore"));
    }
}
