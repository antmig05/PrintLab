package com.printlab.app;

import com.google.gson.Gson;
import com.printlab.app.model.Filamento;
import com.printlab.app.model.Stampa3D;
import com.printlab.app.model.StampaFilamentoDettaglio;
import com.printlab.app.model.enums.EsitoStampa;
import com.printlab.app.model.enums.Materiale;
import com.printlab.app.model.enums.ProblemaComune;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test di {@link PrintLabClient} contro un server HTTP fittizio
 * ({@link com.sun.net.httpserver.HttpServer} su porta effimera) che simula le
 * risposte del backend Spring Boot.
 * <p>
 * Nessun backend reale, nessun LLM reale, nessun TestFX: puro JUnit 5 + JDK.
 */
class PrintLabClientTest {

    private static final Gson GSON = new Gson();

    private HttpServer server;
    private PrintLabClient client;
    private final List<RichiestaCatturata> ricezioni = Collections.synchronizedList(new ArrayList<>());
    /** Risposta che il server fittizio restituirà alla prossima richiesta (persiste fino a nuova impostazione). */
    private final AtomicReference<RispostaCatturata> prossimaRisposta = new AtomicReference<>(new RispostaCatturata(200, "{}"));

    @BeforeEach
    void avviaServerFittizio() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/", this::gestisci);
        server.setExecutor(null);
        server.start();
        client = new PrintLabClient("http://localhost:" + server.getAddress().getPort());
        ricezioni.clear();
        prossimaRisposta.set(new RispostaCatturata(200, "{}"));
    }

    @AfterEach
    void fermaServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Server fittizio                                                   */
    /* ------------------------------------------------------------------ */

    private void gestisci(HttpExchange exchange) throws IOException {
        String metodo = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getRawQuery();

        String corpoRichiesta = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        ricezioni.add(new RichiestaCatturata(metodo, path, query, corpoRichiesta));

        RispostaCatturata risposta = prossimaRisposta.get();
        byte[] payload = risposta.corpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(risposta.status, payload.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(payload);
        }
    }

    private void rispondo(int status, String corpo) {
        prossimaRisposta.set(new RispostaCatturata(status, corpo));
    }

    private RichiestaCatturata ultimaRicezione() {
        assertFalse(ricezioni.isEmpty(), "nessuna richiesta ricevuta dal server fittizio");
        return ricezioni.get(ricezioni.size() - 1);
    }

    /* ------------------------------------------------------------------ */
    /*  DTO di supporto                                                   */
    /* ------------------------------------------------------------------ */

    private static final class RichiestaCatturata {
        final String metodo;
        final String path;
        final String query;
        final String body;

        RichiestaCatturata(String metodo, String path, String query, String body) {
            this.metodo = metodo;
            this.path = path;
            this.query = query;
            this.body = body;
        }
    }

    private static final class RispostaCatturata {
        final int status;
        final String corpo;

        RispostaCatturata(int status, String corpo) {
            this.status = status;
            this.corpo = corpo;
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Test                                                              */
    /* ------------------------------------------------------------------ */

    @Test
    @DisplayName("getFilamenti interpreta elenco JSON (BigDecimal, LocalDateTime, Materiale)")
    void getFilamentiInterpretaElencoJson() throws Exception {
        rispondo(200, """
            [
              {
                "id": 1,
                "nome": "PLA Naturale 1kg",
                "marca": "Hatchbox",
                "colore": "Naturale",
                "materiale": "PLA",
                "pesoOriginale": 1000,
                "pesoResiduo": 450,
                "pesoConsumatoTotale": 550,
                "percentualeUtilizzo": 55.0,
                "sogliaAllarme": 100,
                "dataCreazione": "2026-12-17T10:30:00",
                "ultimaModifica": "2026-12-17T10:30:00"
              }
            ]
            """);

        List<Filamento> filamenti = client.getFilamenti();

        assertEquals(1, filamenti.size());
        Filamento f = filamenti.get(0);
        assertEquals(1L, f.getId());
        assertEquals("PLA Naturale 1kg", f.getNome());
        assertEquals(new BigDecimal("1000"), f.getPesoOriginale());
        assertEquals(new BigDecimal("450"), f.getPesoResiduo());
        assertEquals(Materiale.PLA, f.getMateriale());
        assertEquals(LocalDateTime.of(2026, 12, 17, 10, 30), f.getDataCreazione());

        RichiestaCatturata req = ultimaRicezione();
        assertEquals("GET", req.metodo);
        assertEquals("/filamenti", req.path);
        assertNull(req.query);
    }

    @Test
    @DisplayName("getFilamento / creaFilamento / aggiornaFilamento")
    void getFilamentoCreaEAggiornaFilamento() throws Exception {
        rispondo(200, """
            {"id":1,"nome":"PLA Naturale","marca":"Hatchbox","colore":"Naturale",
             "materiale":"PLA","pesoOriginale":1000,"pesoResiduo":450,
             "pesoConsumatoTotale":550,"percentualeUtilizzo":55,
             "sogliaAllarme":100,"dataCreazione":"2026-12-17T10:30:00",
             "ultimaModifica":"2026-12-17T10:30:00"}
            """);
        Filamento uno = client.getFilamento(1);
        assertEquals(1L, uno.getId());
        assertEquals("PLA Naturale", uno.getNome());

        rispondo(200, """
            {"id":2,"nome":"PLA Rosso 2kg","marca":"Sunlu","colore":"Rosso",
             "materiale":"PLA","pesoOriginale":2000,"pesoResiduo":2000,
             "pesoConsumatoTotale":0,"percentualeUtilizzo":0,
             "sogliaAllarme":100,"dataCreazione":"2026-12-17T11:00:00",
             "ultimaModifica":"2026-12-17T11:00:00"}
            """);
        Filamento daCreare = new Filamento(2L, "PLA Rosso 2kg", "Sunlu", "Rosso",
                Materiale.PLA, new BigDecimal("2000"), new BigDecimal("2000"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 11, 0), LocalDateTime.of(2026, 12, 17, 11, 0));
        Filamento creato = client.creaFilamento(daCreare);
        assertEquals(2L, creato.getId());
        assertEquals("PLA Rosso 2kg", creato.getNome());

        rispondo(200, """
            {"id":2,"nome":"PLA Rosso 2kg Aggiornato","marca":"Sunlu","colore":"Rosso",
             "materiale":"PLA","pesoOriginale":2000,"pesoResiduo":2000,
             "pesoConsumatoTotale":0,"percentualeUtilizzo":0,
             "sogliaAllarme":50,"dataCreazione":"2026-12-17T11:00:00",
             "ultimaModifica":"2026-12-17T11:30:00"}
            """);
        Filamento daAggiornare = new Filamento(2L, "PLA Rosso 2kg Aggiornato", "Sunlu", "Rosso",
                Materiale.PLA, new BigDecimal("2000"), new BigDecimal("2000"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("50"),
                LocalDateTime.of(2026, 12, 17, 11, 0), LocalDateTime.of(2026, 12, 17, 11, 30));
        Filamento aggiornato = client.aggiornaFilamento(2, daAggiornare);
        assertEquals(2L, aggiornato.getId());
        assertEquals(new BigDecimal("50"), aggiornato.getSogliaAllarme());

        RichiestaCatturata ultimo = ultimaRicezione();
        assertEquals("PUT", ultimo.metodo);
        assertEquals("/filamenti/2", ultimo.path);
    }

    @Test
    @DisplayName("eliminaFilamento: 200 OK e 400 blocco trenta giorni con messaggio da errore")
    void eliminaFilamento200E400BloccoTrentaGiorni() throws Exception {
        rispondo(200, "{\"messaggio\":\"Bobina eliminata\"}");
        client.eliminaFilamento(1); // nessuna eccezione attesa

        rispondo(400, "{\"errore\":\"Non è possibile eliminare: esistono stampe associate negli ultimi 30 giorni\",\"codice_regola\":\"RB-4\"}");
        ServizioException ex = assertThrows(ServizioException.class,
                () -> client.eliminaFilamento(2));
        assertEquals(400, ex.getStatusCode());
        assertTrue(ex.getMessage().contains("30 giorni"),
                "il messaggio deve essere estratto dal campo JSON errore: " + ex.getMessage());

        RichiestaCatturata ultimo = ultimaRicezione();
        assertEquals("DELETE", ultimo.metodo);
        assertEquals("/filamenti/2", ultimo.path);
    }

    @Test
    @DisplayName("getStampe / cercaStampe invia query parametri nome, esito, materiale")
    void getStampeECercaStampeInviaQueryParam() throws Exception {
        rispondo(200, "[]");
        List<Stampa3D> tutte = client.getStampe();
        assertTrue(tutte.isEmpty());

        rispondo(200, "[]");
        client.cercaStampe("Test Bench", EsitoStampa.WARPING, "PLA");

        RichiestaCatturata req = ultimaRicezione();
        assertEquals("GET", req.metodo);
        assertEquals("/stampe", req.path);
        assertNotNull(req.query);
        assertTrue(req.query.contains("nome=Test+Bench"), "query deve contenere nome: " + req.query);
        assertTrue(req.query.contains("esito=Warping"), "query deve contenere esito: " + req.query);
        assertTrue(req.query.contains("materiale=PLA"), "query deve contenere materiale: " + req.query);
    }

    @Test
    @DisplayName("creaStampa invia body snake_case con id_filamento e peso_consumato e interpreta risposta")
    void creaStampaInviaFormatoSnakeCaseEInterpretaRisposta() throws Exception {
        rispondo(200, """
            {"id":5,"nome":"Miniatura Test","esito":"Successo","descrizione":"prova",
             "dataCreazione":"2026-12-17T10:30:00","problemaComune":null,
             "llmDiagnosisJson":null,"consumoTotaleFilamento":70}
            """);

        Map<Long, BigDecimal> consumi = Map.of(
                1L, new BigDecimal("50"),
                2L, new BigDecimal("20"));

        Stampa3D risposta = client.creaStampa("Miniatura Test", EsitoStampa.SUCCESSO, "prova", consumi);

        assertEquals(5L, risposta.getId());
        assertEquals("Miniatura Test", risposta.getNome());
        assertEquals(EsitoStampa.SUCCESSO, risposta.getEsito());
        assertEquals(new BigDecimal("70"), risposta.getConsumoTotaleFilamento());

        RichiestaCatturata req = ultimaRicezione();
        assertEquals("POST", req.metodo);
        assertEquals("/stampe", req.path);
        assertTrue(req.body.contains("\"id_filamento\""), "body deve contenere id_filamento: " + req.body);
        assertTrue(req.body.contains("\"peso_consumato\""), "body deve contenere peso_consumato: " + req.body);
        assertTrue(req.body.contains("\"nome\":\"Miniatura Test\""), "body deve contenere nome: " + req.body);
        assertTrue(req.body.contains("\"esito\":\"Successo\""), "body deve contenere esito: " + req.body);
    }

    @Test
    @DisplayName("creaStampa: violazione RB-2 lancia 422 e RB-3 lancia 409")
    void creaStampaViolazioneRb2Lancia422ERb3Lancia409() throws Exception {
        rispondo(422, "{\"errore\":\"Peso consumato eccede il residuo disponibile nella bobina\",\"codice_regola\":\"RB-2\"}");
        ServizioException ex422 = assertThrows(ServizioException.class,
                () -> client.creaStampa("Test", EsitoStampa.FALLIMENTO, "d",
                        Map.of(1L, new BigDecimal("999"))));
        assertEquals(422, ex422.getStatusCode());
        assertTrue(ex422.getMessage().contains("residuo"), ex422.getMessage());

        rispondo(409, "{\"errore\":\"Somma pesi consumati eccede il peso totale delle bobine associate\",\"codice_regola\":\"RB-3\"}");
        ServizioException ex409 = assertThrows(ServizioException.class,
                () -> client.creaStampa("Test", EsitoStampa.SUCCESSO, "d",
                        Map.of(1L, new BigDecimal("50"))));
        assertEquals(409, ex409.getStatusCode());
        assertTrue(ex409.getMessage().contains("peso totale"), ex409.getMessage());

        RichiestaCatturata ultimo = ultimaRicezione();
        assertTrue(ultimo.body.contains("\"id_filamento\""), "body deve contenere id_filamento: " + ultimo.body);
        assertTrue(ultimo.body.contains("\"peso_consumato\""), "body deve contenere peso_consumato: " + ultimo.body);
    }

    @Test
    @DisplayName("inizializzaDb invia POST senza body e interpreta record bobine/stampe")
    void inizializzaDbInviaPostSenzaBodyEInterpretaRecord() throws Exception {
        rispondo(200, "{\"record\":{\"bobine\":13,\"stampe\":12,\"associazioni\":25}}");

        Map<String, Integer> record = client.inizializzaDb();

        assertEquals(13, record.get("bobine"));
        assertEquals(12, record.get("stampe"));

        RichiestaCatturata req = ultimaRicezione();
        assertEquals("POST", req.metodo);
        assertEquals("/inizializza", req.path);
        assertEquals("", req.body, "POST /inizializza non deve inviare body");
    }

    @Test
    @DisplayName("generaDiagnosi invia id_stampa e problema_comune e restituisce JSON")
    void generaDiagnosiInviaIdStampaEProblemaERestituisceJson() throws Exception {
        rispondo(200, """
            {"problema":"Warping","gravita":"Media",
             "cause_possibili":["Piattaforma non livellata"],
             "soluzione":"Livellare la piattaforma",
             "azioni_consigliate":["Usare brim"],
             "parametri_raccomandati":{"temperatura_ugello":"200-210°C"}}
            """);

        String json = client.generaDiagnosi(3, ProblemaComune.WARPING);

        assertTrue(json.contains("Warping"), "risposta deve contenere il problema: " + json);
        assertTrue(json.contains("Media"), "risposta deve contenere la gravità: " + json);

        RichiestaCatturata req = ultimaRicezione();
        assertEquals("POST", req.metodo);
        assertEquals("/api/diagnosis", req.path);
        assertTrue(req.body.contains("\"id_stampa\""), "body deve contenere id_stampa: " + req.body);
        assertTrue(req.body.contains("\"problema_comune\""), "body deve contenere problema_comune: " + req.body);
        assertTrue(req.body.contains("Warping"), "body deve contenere il problema: " + req.body);

        // Caso errore 500 con {"errore": "..."} -> ServizioException
        rispondo(500, "{\"errore\":\"Servizio di diagnosi non configurato. Impostare la chiave API NVIDIA.\"}");
        ServizioException ex = assertThrows(ServizioException.class,
                () -> client.generaDiagnosi(3, ProblemaComune.WARPING));
        assertEquals(500, ex.getStatusCode());
        assertTrue(ex.getMessage().contains("chiave API NVIDIA"), ex.getMessage());
    }

    @Test
    @DisplayName("Errore 500 testo semplice (non JSON): messaggio generico")
    void erroreNonJsonRestituisceMessaggioGenerico() throws Exception {
        rispondo(500, "Internal Server Error");

        ServizioException ex = assertThrows(ServizioException.class,
                () -> client.getFilamenti());
        assertEquals(500, ex.getStatusCode());
        assertEquals("Errore del servizio", ex.getMessage());
    }

    @Test
    @DisplayName("getFilamentiPerStampa: 200 parsing DTO e 404 lancia ServizioException")
    void getFilamentiPerStampa200EParsingDto() throws Exception {
        rispondo(200, """
            [
              {"idFilamento":5,"nomeFilamento":"PETG Trasparente","materiale":"PETG","pesoConsumato":150},
              {"idFilamento":6,"nomeFilamento":"PETG Verde","materiale":"PETG","pesoConsumato":150}
            ]
            """);

        List<StampaFilamentoDettaglio> filamenti = client.getFilamentiPerStampa(3);

        assertEquals(2, filamenti.size());
        StampaFilamentoDettaglio primo = filamenti.get(0);
        assertEquals(5L, primo.getIdFilamento());
        assertEquals("PETG Trasparente", primo.getNomeFilamento());
        assertEquals("PETG", primo.getMateriale());
        assertEquals(new BigDecimal("150"), primo.getPesoConsumato());
        assertEquals("PETG Trasparente (150g)", primo.formattaRiepilogo());

        RichiestaCatturata req = ultimaRicezione();
        assertEquals("GET", req.metodo);
        assertEquals("/stampe/3/filamenti", req.path);

        // 404 -> ServizioException
        rispondo(404, "{\"errore\":\"Stampa id 99999 non trovata\"}");
        ServizioException ex = assertThrows(ServizioException.class,
                () -> client.getFilamentiPerStampa(99999));
        assertEquals(404, ex.getStatusCode());
    }

    @Test
    @DisplayName("getFilamentiPerTutteLeStampe: 200 parsing Map<Long, List<StampaFilamentoDettaglio>>")
    void getFilamentiPerTutteLeStampe200EParsingMappa() throws Exception {
        rispondo(200, """
            {
              "3": [
                {"idFilamento":5,"nomeFilamento":"PETG Trasparente","materiale":"PETG","pesoConsumato":150},
                {"idFilamento":6,"nomeFilamento":"PETG Verde","materiale":"PETG","pesoConsumato":150}
              ],
              "1": [
                {"idFilamento":1,"nomeFilamento":"PLA Bianco","materiale":"PLA","pesoConsumato":40}
              ]
            }
            """);

        Map<Long, List<StampaFilamentoDettaglio>> mappa = client.getFilamentiPerTutteLeStampe();

        assertEquals(2, mappa.size());
        assertTrue(mappa.containsKey(3L));
        assertEquals(2, mappa.get(3L).size());
        assertTrue(mappa.containsKey(1L));
        assertEquals(1, mappa.get(1L).size());
        StampaFilamentoDettaglio f = mappa.get(1L).get(0);
        assertEquals("PLA Bianco", f.getNomeFilamento());
        assertEquals("PLA", f.getMateriale());

        RichiestaCatturata req = ultimaRicezione();
        assertEquals("GET", req.metodo);
        assertEquals("/stampe/filamenti", req.path);
    }

    @Test
    @DisplayName("Servizio non raggiungibile dopo stop: lancia IOException")
    void servizioNonRaggiungibileLanciaIOException() throws Exception {
        server.stop(0);

        assertThrows(java.io.IOException.class, () -> client.getFilamenti());
    }
}
