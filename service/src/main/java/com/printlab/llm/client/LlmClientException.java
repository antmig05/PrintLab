package com.printlab.llm.client;

/**
 * Eccezione di dominio lanciata da {@link NvidiaLlmClient} in caso di errore
 * nella comunicazione con l'API NVIDIA LLM (autenticazione, rate limit,
 * timeout, risposta non parsabile, ecc.).
 * <p>
 * Permette ai componenti successivi del ciclo Reflection
 * (validatore, reflection loop, fallback) di distinguere un errore LLM
 * da un errore di business e di restituire un messaggio amichevole all'utente (RF-7).
 */
public class LlmClientException extends RuntimeException {

    private final Integer codiceHttp;

    public LlmClientException(String messaggio) {
        super(messaggio);
        this.codiceHttp = null;
    }

    public LlmClientException(String messaggio, Integer codiceHttp) {
        super(messaggio);
        this.codiceHttp = codiceHttp;
    }

    public LlmClientException(String messaggio, Throwable causa) {
        super(messaggio, causa);
        this.codiceHttp = null;
    }

    public LlmClientException(String messaggio, Throwable causa, Integer codiceHttp) {
        super(messaggio, causa);
        this.codiceHttp = codiceHttp;
    }

    public Integer getCodiceHttp() {
        return codiceHttp;
    }
}
