package com.printlab.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Esito di una stampa 3D.
 * <p>
 * Contiene esattamente i <b>9 valori</b> previsti da SPEC.md / MODELLO_DATI.md.
 * <b>Distinto</b> da {@link ProblemaComune} (che ha 8 valori per RF-14).
 * <p>
 * La serializzazione JSON espone l'etichetta (es. {@code "Successo"}) e non il
 * nome dell'enum (es. {@code "SUCCESSO"}), coerente con {@code API.md}.
 */
public enum EsitoStampa {
    SUCCESSO("Successo"),
    FALLIMENTO("Fallimento"),
    RITIRO("Ritiro"),
    WARPING("Warping"),
    OSTRUZIONE("Ostruzione"),
    DELAMINAZIONE("Delaminazione"),
    PONTEGGIO_FALLITO("Ponteggio fallito"),
    ARRICCIAMENTO_CURLING("Arricciamento (Curling)"),
    PICCOLE_BOLLE("Piccole bolle");

    private final String etichetta;

    EsitoStampa(String etichetta) {
        this.etichetta = etichetta;
    }

    @JsonValue
    public String getEtichetta() {
        return etichetta;
    }

    @JsonCreator
    public static EsitoStampa daEtichetta(String etichetta) {
        if (etichetta == null) {
            return null;
        }
        for (EsitoStampa valore : values()) {
            if (valore.etichetta.equalsIgnoreCase(etichetta)) {
                return valore;
            }
        }
        throw new IllegalArgumentException("Esito di stampa non valido: " + etichetta);
    }

    @Override
    public String toString() {
        return etichetta;
    }
}
