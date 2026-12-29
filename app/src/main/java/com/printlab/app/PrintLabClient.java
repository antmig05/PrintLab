package com.printlab.app;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.printlab.app.model.Filamento;
import com.printlab.app.model.Stampa3D;
import com.printlab.app.model.StampaFilamentoDettaglio;
import com.printlab.app.model.enums.EsitoStampa;
import com.printlab.app.model.enums.Materiale;
import com.printlab.app.model.enums.ProblemaComune;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unico punto di accesso REST al backend Spring Boot di PrintLab.
 * <p>
 * Espone tutti i metodi necessari ai controller JavaFX per interagire
 * con il backend tramite chiamate HTTP sincroniche (bloccanti).
 * <p>
 * Le chiamate devono essere avvolte in {@link EsecutoreAsincrono#esegui}
 * per non bloccare il thread JavaFX.
 *
 * @see EsecutoreAsincrono
 * @see ServizioException
 */
public class PrintLabClient {

    public static final String INDIRIZZO_SERVIZIO = System.getProperty("printlab.servizio", "http://localhost:8080");

    private final HttpClient httpClient;
    private final Gson gson;

    private final String baseUrl;


    public PrintLabClient(){
        this(INDIRIZZO_SERVIZIO);
    }

    public PrintLabClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(10))
                .build();

        this.gson = new GsonBuilder()
                // Adapter per LocalDateTime (ISO-8601)
                .registerTypeAdapter(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
                    @Override
                    public JsonElement serialize(LocalDateTime src, Type typeOfSrc, JsonSerializationContext context) {
                        return new JsonPrimitive(src.toString());
                    }
                })
                .registerTypeAdapter(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
                    @Override
                    public LocalDateTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
                        return LocalDateTime.parse(json.getAsString());
                    }
                })
                // Adapter per EsitoStampa (usa getEtichetta / daEtichetta)
                .registerTypeAdapter(EsitoStampa.class, new JsonSerializer<EsitoStampa>() {
                    @Override
                    public JsonElement serialize(EsitoStampa src, Type typeOfSrc, JsonSerializationContext context) {
                        return new JsonPrimitive(src.getEtichetta());
                    }
                })
                .registerTypeAdapter(EsitoStampa.class, new JsonDeserializer<EsitoStampa>() {
                    @Override
                    public EsitoStampa deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
                        return EsitoStampa.daEtichetta(json.getAsString());
                    }
                })
                // Adapter per ProblemaComune (usa getEtichetta / daEtichetta)
                .registerTypeAdapter(ProblemaComune.class, new JsonSerializer<ProblemaComune>() {
                    @Override
                    public JsonElement serialize(ProblemaComune src, Type typeOfSrc, JsonSerializationContext context) {
                        return new JsonPrimitive(src.getEtichetta());
                    }
                })
                .registerTypeAdapter(ProblemaComune.class, new JsonDeserializer<ProblemaComune>() {
                    @Override
                    public ProblemaComune deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
                        return ProblemaComune.daEtichetta(json.getAsString());
                    }
                })
                // Adapter per Materiale (usa getEtichetta / daEtichetta)
                .registerTypeAdapter(Materiale.class, new JsonSerializer<Materiale>() {
                    @Override
                    public JsonElement serialize(Materiale src, Type typeOfSrc, JsonSerializationContext context) {
                        return new JsonPrimitive(src.getEtichetta());
                    }
                })
                .registerTypeAdapter(Materiale.class, new JsonDeserializer<Materiale>() {
                    @Override
                    public Materiale deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
                        return Materiale.daEtichetta(json.getAsString());
                    }
                })
                .create();
    }

    // ------------------------------------------------------------------
    // Helper interni
    // ------------------------------------------------------------------

    private String estraiErrore(String body) {
        try {
            JsonObject obj = gson.fromJson(body, JsonObject.class);
            if (obj != null && obj.has("errore")) {
                return obj.get("errore").getAsString();
            }
        } catch (Exception e) {
            // ignora, il body non è un JSON valido o non contiene "errore"
        }
        return "Errore del servizio";
    }

    private void verificaRisposta(HttpResponse<String> response) throws ServizioException {
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            String msg = estraiErrore(response.body());
            throw new ServizioException(status, msg);
        }
    }

    // ------------------------------------------------------------------
    // Filamenti
    // ------------------------------------------------------------------

    public List<Filamento> getFilamenti() throws ServizioException, IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/filamenti"))
                .GET()
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        Type listType = new TypeToken<List<Filamento>>() {}.getType();
        return gson.fromJson(response.body(), listType);
    }

    public Filamento getFilamento(long id) throws ServizioException, IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/filamenti/" + id))
                .GET()
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        return gson.fromJson(response.body(), Filamento.class);
    }

    public Filamento creaFilamento(Filamento f) throws ServizioException, IOException, InterruptedException {
        String json = gson.toJson(f);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/filamenti"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        return gson.fromJson(response.body(), Filamento.class);
    }

    public Filamento aggiornaFilamento(long id, Filamento f) throws ServizioException, IOException, InterruptedException {
        String json = gson.toJson(f);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/filamenti/" + id))
                .header("Content-Type", "application/json")
                .method("PUT", HttpRequest.BodyPublishers.ofString(json))
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        return gson.fromJson(response.body(), Filamento.class);
    }

    public void eliminaFilamento(long id) throws ServizioException, IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/filamenti/" + id))
                .DELETE()
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
    }

    // ------------------------------------------------------------------
    // Stampe
    // ------------------------------------------------------------------

    public List<Stampa3D> getStampe() throws ServizioException, IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/stampe"))
                .GET()
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        Type listType = new TypeToken<List<Stampa3D>>() {}.getType();
        return gson.fromJson(response.body(), listType);
    }

    public List<Stampa3D> cercaStampe(String nome, EsitoStampa esito, String materiale)
            throws ServizioException, IOException, InterruptedException {
        StringBuilder url = new StringBuilder(baseUrl + "/stampe?");
        boolean primo = true;

        if (nome != null && !nome.isBlank()) {
            url.append("nome=").append(URLEncoder.encode(nome, StandardCharsets.UTF_8));
            primo = false;
        }
        if (esito != null) {
            if (!primo) url.append("&");
            url.append("esito=").append(URLEncoder.encode(esito.getEtichetta(), StandardCharsets.UTF_8));
            primo = false;
        }
        if (materiale != null && !materiale.isBlank()) {
            if (!primo) url.append("&");
            url.append("materiale=").append(URLEncoder.encode(materiale, StandardCharsets.UTF_8));
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url.toString()))
                .GET()
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        Type listType = new TypeToken<List<Stampa3D>>() {}.getType();
        return gson.fromJson(response.body(), listType);
    }

    public Stampa3D creaStampa(String nome, EsitoStampa esito, String descrizione,
                               Map<Long, BigDecimal> consumiPerFilamento)
            throws ServizioException, IOException, InterruptedException {

        List<Map<String, Object>> filamenti = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : consumiPerFilamento.entrySet()) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("id_filamento", entry.getKey());
            f.put("peso_consumato", entry.getValue());
            filamenti.add(f);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nome", nome);
        body.put("esito", esito.getEtichetta());
        body.put("descrizione", descrizione);
        body.put("filamenti", filamenti);

        String json = gson.toJson(body);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/stampe"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        return gson.fromJson(response.body(), Stampa3D.class);
    }

    // ------------------------------------------------------------------
    // Stampe - filamenti utilizzati
    // ------------------------------------------------------------------

    /**
     * Restituisce le bobine utilizzate da una determinata stampa 3D.
     *
     * @param idStampa id della stampa
     * @return elenco di {@link StampaFilamentoDettaglio} (mai {@code null})
     * @throws ServizioException se il backend restituisce un errore (es. 404)
     * @throws IOException       se la richiesta HTTP fallisce
     * @throws InterruptedException se il thread è interrotto
     */
    public List<StampaFilamentoDettaglio> getFilamentiPerStampa(long idStampa)
            throws ServizioException, IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/stampe/" + idStampa + "/filamenti"))
                .GET()
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        Type listType = new TypeToken<List<StampaFilamentoDettaglio>>() {}.getType();
        return gson.fromJson(response.body(), listType);
    }

    /**
     * Restituisce una mappa che associa a ogni ID stampa l'elenco delle bobine
     * utilizzate, deserializzata come {@code Map<Long, List<StampaFilamentoDettaglio>>}.
     *
     * @return mappa idStampa -> elenco bobine (mai {@code null})
     * @throws ServizioException se il backend restituisce un errore
     * @throws IOException       se la richiesta HTTP fallisce
     * @throws InterruptedException se il thread è interrotto
     */
    public Map<Long, List<StampaFilamentoDettaglio>> getFilamentiPerTutteLeStampe()
            throws ServizioException, IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/stampe/filamenti"))
                .GET()
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        Type mapType = new TypeToken<Map<Long, List<StampaFilamentoDettaglio>>>() {}.getType();
        return gson.fromJson(response.body(), mapType);
    }

    // ------------------------------------------------------------------
    // Inizializzazione DB
    // ------------------------------------------------------------------

    public Map<String, Integer> inizializzaDb() throws ServizioException, IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/inizializza"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .timeout(java.time.Duration.ofSeconds(10))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);

        JsonObject obj = gson.fromJson(response.body(), JsonObject.class);
        JsonObject record = obj.getAsJsonObject("record");
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("bobine", record.get("bobine").getAsInt());
        result.put("stampe", record.get("stampe").getAsInt());
        return result;
    }

    // ------------------------------------------------------------------
    // Diagnosi LLM
    // ------------------------------------------------------------------

    public String generaDiagnosi(long idStampa, ProblemaComune problema)
            throws ServizioException, IOException, InterruptedException {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id_stampa", idStampa);
        body.put("problema_comune", problema.getEtichetta());

        String json = gson.toJson(body);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/diagnosis"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .timeout(java.time.Duration.ofSeconds(30))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        verificaRisposta(response);
        return response.body();
    }
}
