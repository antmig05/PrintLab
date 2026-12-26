package com.printlab.app;

/**
 * Eccezione lanciata quando il backend Spring Boot restituisce uno status HTTP
 * non 2xx. Contiene il codice di stato e il messaggio di errore estratto
 * dal campo {@code "errore"} del JSON di risposta.
 */
public class ServizioException extends Exception {

    private final int statusCode;

    public ServizioException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
