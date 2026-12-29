package com.printlab.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestore centralizzato degli errori di richiesta per i controller REST.
 * <p>
 * Restituisce sempre un corpo JSON coerente con {@code docs/API.md}
 * ({@code {"errore": "..."}}) invece di pagine di errore predefinite di Spring Boot:
 * <ul>
 *   <li>{@link HttpMessageNotReadableException} (JSON malformato) &rarr; {@code 400 Bad Request}</li>
 *   <li>{@link MethodArgumentTypeMismatchException} (parametro errato) &rarr; {@code 400 Bad Request}</li>
 * </ul>
 */
@RestControllerAdvice
public class GestoreErrori {

    /**
     * Gestisce un corpo della richiesta JSON non leggibile o malformato.
     *
     * @param e eccezione di lettura del messaggio HTTP
     * @return {@code 400 Bad Request} con {@code {"errore": "..."}}
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Object> gestioneJsonMalformato(HttpMessageNotReadableException e) {
        Map<String, String> errore = new LinkedHashMap<>();
        errore.put("errore", "Corpo della richiesta JSON non valido o malformato.");
        return ResponseEntity.badRequest().body(errore);
    }

    /**
     * Gestisce un parametro di richiesta dal tipo non convertibile
     * (es. id passato come testo invece che numero).
     *
     * @param e eccezione di mismatch del tipo di argomento
     * @return {@code 400 Bad Request} con {@code {"errore": "..."}}
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> gestioneParametroNonValido(MethodArgumentTypeMismatchException e) {
        Map<String, String> errore = new LinkedHashMap<>();
        String parametro = e.getName() != null ? e.getName() : "parametro";
        errore.put("errore", "Parametro non valido: '" + parametro + "'.");
        return ResponseEntity.badRequest().body(errore);
    }
}
