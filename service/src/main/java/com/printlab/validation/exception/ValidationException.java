package com.printlab.validation.exception;

import org.springframework.http.HttpStatus;

/**
 * Eccezione lanciata dagli handler della catena di responsabilit&agrave; quando una
 * regola di business (RB-1, RB-2, RB-3, RB-4) non &egrave; soddisfatta durante la
 * validazione preliminare al salvataggio di una stampa.
 * <p>
 * Porta con s&eacute; il codice HTTP da restituire al client e un codice
 * identificativo della regola violata, cos&igrave; che il controller possa
 * mappare l'errore sul relativo codice di risposta API:
 * <ul>
 *   <li>{@code 422} per la violazione di RB-2 (consumo eccedente il residuo)</li>
 *   <li>{@code 409} per la violazione di RB-3 (somma pesi > peso totale bobine)</li>
 * </ul>
 *
 * @see com.printlab.validation.handler.ValidationHandler
 * @see com.printlab.validation.chain.ValidationChain
 */
public class ValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final HttpStatus httpStatus;
    private final String codiceRegola;

    /**
     * Costruisce l'eccezione con messaggio, codice HTTP e codice di regola.
     *
     * @param message    messaggio descrittivo dell'errore di validazione
     * @param httpStatus codice HTTP da restituire (es. {@link HttpStatus#UNPROCESSABLE_ENTITY},
     *                   {@link HttpStatus#CONFLICT})
     * @param codiceRegola identificativo della regola di business violata (es. {@code RB-2}, {@code RB-3})
     */
    public ValidationException(String message, HttpStatus httpStatus, String codiceRegola) {
        super(message);
        this.httpStatus = httpStatus;
        this.codiceRegola = codiceRegola;
    }

    /**
     * Costruisce l'eccezione con messaggio e codice HTTP (senza codice di regola specifico).
     *
     * @param message    messaggio descrittivo dell'errore di validazione
     * @param httpStatus codice HTTP da restituire al client
     */
    public ValidationException(String message, HttpStatus httpStatus) {
        this(message, httpStatus, null);
    }

    /**
     * Restituisce il codice HTTP associato all'errore di validazione.
     *
     * @return codice HTTP (mai {@code null})
     */
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    /**
     * Restituisce il codice identificativo della regola di business violata, o
     * {@code null} se non specificato.
     *
     * @return codice regola (es. {@code RB-2}, {@code RB-3}) o {@code null}
     */
    public String getCodiceRegola() {
        return codiceRegola;
    }
}
