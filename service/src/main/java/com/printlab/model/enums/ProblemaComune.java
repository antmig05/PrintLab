package com.printlab.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Problema comune di stampa 3D selezionabile dall'utente per invocare la diagnosi LLM.
 * <p>
 * Contiene esattamente gli <b>8 valori</b> previsti da RF-14.
 * <b>Distinto</b> da {@link EsitoStampa} (che ha 9 valori).
 * <p>
 * La serializzazione JSON espone l'etichetta (es. {@code "Warping"}) e non il
 * nome dell'enum (es. {@code "WARPING"}), coerente con {@code API.md}.
 */
public enum ProblemaComune {
    WARPING("Warping"),
    STRINGING("Stringing"),
    RITIRO("Ritiro"),
    OSTRUZIONE("Ostruzione"),
    DELAMINAZIONE("Delaminazione"),
    PONTEGGIO_FALLITO("Ponteggio fallito"),
    ARRICCIAMENTO_CURLING("Arricciamento (Curling)"),
    PICCOLE_BOLLE("Piccole bolle");

    private final String etichetta;

    ProblemaComune(String etichetta) {
        this.etichetta = etichetta;
    }

    @JsonValue
    public String getEtichetta() {
        return etichetta;
    }

    @JsonCreator
    public static ProblemaComune daEtichetta(String etichetta) {
        if (etichetta == null) {
            return null;
        }
        for (ProblemaComune valore : values()) {
            if (valore.etichetta.equalsIgnoreCase(etichetta)) {
                return valore;
            }
        }
        throw new IllegalArgumentException("Problema comune non valido: " + etichetta);
    }

    @Override
    public String toString() {
        return etichetta;
    }
}
