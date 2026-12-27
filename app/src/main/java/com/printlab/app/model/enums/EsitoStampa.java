package com.printlab.app.model.enums;

/**
 * Esito di una stampa 3D (modello client-side).
 * <p>
 * Contiene esattamente i 9 valori previsti da {@code SPEC.md} / {@code MODELLO_DATI.md}.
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

    public String getEtichetta() {
        return etichetta;
    }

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
