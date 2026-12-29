package com.printlab.llm.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Client HTTP verso l'API NVIDIA LLM per la generazione di diagnosi di stampa 3D.
 * <p>
 * Utilizza {@link RestTemplate} (già disponibile tramite {@code spring-boot-starter-web})
 * e invoca l'endpoint compatibile OpenAI {@code POST {baseUrl}/chat/completions}.
 * <p>
 * Per la conversione JSON si usa {@link Gson} (nessuna dipendenza da Jackson).
 * <p>
 * Il bean è iniettabile e facilmente mockabile nei test (task 10.2): nessuna
 * connessione al modello NVIDIA reale viene eseguita durante i test automatizzati.
 *
 * @see com.printlab.llm.DiagnosisGenerator
 * @see LlmClientException
 */
@Service
public class NvidiaLlmClient {

    private static final String CHAT_COMPLETIONS_PATH = "/chat/completions";

    private final RestTemplate restTemplate;
    private final Gson gson;

    @Value("${llm.api-key:}")
    private String apiKey;

    @Value("${llm.base-url:}")
    private String baseUrl;

    @Value("${llm.model:}")
    private String model;

    public NvidiaLlmClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(30000);
        this.restTemplate = new RestTemplate(factory);
        this.gson = new Gson();
    }

    /**
     * Invia un prompt all'API NVIDIA e restituisce il contenuto testuale della
     * risposta (raw JSON string estratto da {@code choices[0].message.content}).
     *
     * @param prompt prompt descrittivo della stampa e del problema da diagnosticare
     * @return testo della risposta LLM (mai {@code null} se la chiamata ha successo)
     * @throws LlmClientException in caso di errore di autenticazione, rate limit,
     *                            timeout, errore server o risposta non parsabile
     */
    public String generaDiagnosi(String prompt) throws LlmClientException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmClientException(
                    "Chiave API NVIDIA non configurata: impossibile contattare il servizio di diagnosi.");
        }
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new LlmClientException(
                    "URL base del servizio NVIDIA LLM non configurato (llm.base-url).");
        }
        if (model == null || model.isBlank()) {
            throw new LlmClientException(
                    "Modello NVIDIA LLM non configurato (llm.model).");
        }

        String url = baseUrl.endsWith("/")
                ? baseUrl + CHAT_COMPLETIONS_PATH.substring(1)
                : baseUrl + CHAT_COMPLETIONS_PATH;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        try {
            String body = gson.toJson(Map.of(
                    "model", model,
                    "messages", List.of(Map.of("role", "user", "content", prompt)),
                    "temperature", 0.2,
                    "max_tokens", 10000,
                    "chat_template_kwargs", Map.of("enable_thinking", false)
            ));

            HttpEntity<String> request = new HttpEntity<>(body, headers);

            int maxTentativi = 3;
            int tentativo = 0;
            while (true) {
                try {
                    ResponseEntity<String> response = restTemplate.exchange(
                            url, HttpMethod.POST, request, String.class);
                    return estraiContenutoRisposta(response.getBody());
                } catch (HttpClientErrorException.TooManyRequests e) {
                    tentativo++;
                    if (tentativo >= maxTentativi) {
                        throw new LlmClientException(
                                "Servizio di diagnosi temporaneamente sovraccarico (rate limit), riprova più tardi.",
                                e.getStatusCode().value());
                    }
                    try {
                        Thread.sleep(1000L * tentativo);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new LlmClientException("Interruzione durante il retry NVIDIA.", ie);
                    }
                } catch (HttpClientErrorException.Unauthorized
                         | HttpClientErrorException.Forbidden e) {
                    throw new LlmClientException(
                            "Errore di autenticazione con il servizio NVIDIA LLM.",
                            e.getStatusCode().value());
                } catch (HttpServerErrorException e) {
                    throw new LlmClientException(
                            "Errore temporaneo del servizio NVIDIA LLM, riprova più tardi.",
                            e.getStatusCode().value());
                } catch (RestClientException e) {
                    throw new LlmClientException(
                            "Impossibile contattare il servizio di diagnosi NVIDIA: " + e.getMessage(),
                            e);
                }
            }
        } catch (LlmClientException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmClientException("Errore durante la chiamata all'API NVIDIA LLM.", e);
        }
    }

    /**
     * Estrae il contenuto testuale dalla risposta JSON dell'API NVIDIA.
     *
     * @param responseBody corpo della risposta HTTP
     * @return contenuto di {@code choices[0].message.content}
     * @throws LlmClientException se il corpo non è parsabile o manca il campo atteso
     */
    private String estraiContenutoRisposta(String responseBody) throws LlmClientException {
        if (responseBody == null || responseBody.isBlank()) {
            throw new LlmClientException("Risposta vuota dal servizio NVIDIA LLM.");
        }
        try {
            JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
            JsonArray scelte = root.getAsJsonArray("choices");
            if (scelte == null || scelte.size() == 0) {
                throw new LlmClientException("Risposta NVIDIA LLM senza campo 'choices'.");
            }
            JsonObject primo = scelte.get(0).getAsJsonObject();
            JsonObject messaggio = primo.getAsJsonObject("message");
            if (messaggio == null || !messaggio.has("content")) {
                throw new LlmClientException("Risposta NVIDIA LLM senza campo 'content'.");
            }
            return messaggio.get("content").getAsString();
        } catch (LlmClientException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmClientException("Impossibile parsare la risposta NVIDIA LLM: " + e.getMessage(), e);
        }
    }
}
