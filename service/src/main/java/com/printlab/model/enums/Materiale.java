package com.printlab.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Tipo di materiale del filamento (bobina).
 * Valori coerenti con {@code MODELLO_DATI.md} (ENUM 'PLA','ABS','PETG','TPU','PVA','Other').
 * Utilizzato anche per il raggruppamento consumi per materiale (RB-5).
 * <p>
 * La serializzazione JSON espone l'etichetta (es. {@code "PLA"}) e non il
 * nome dell'enum, coerente con {@code API.md}.
 */
public enum Materiale {
    PLA("PLA"),
    ABS("ABS"),
    PETG("PETG"),
    TPU("TPU"),
    PVA("PVA"),
    Other("Altro");

    private final String etichetta;

    Materiale(String etichetta) {
        this.etichetta = etichetta;
    }

    @JsonValue
    public String getEtichetta() {
        return etichetta;
    }

    @JsonCreator
    public static Materiale daEtichetta(String etichetta) {
        if (etichetta == null) {
            return null;
        }
        for (Materiale valore : values()) {
            if (valore.etichetta.equalsIgnoreCase(etichetta)
                    || valore.name().equalsIgnoreCase(etichetta)) {
                return valore;
            }
        }
        throw new IllegalArgumentException("Materiale non valido: " + etichetta);
    }

    @Override
    public String toString() {
        return etichetta;
    }
}
