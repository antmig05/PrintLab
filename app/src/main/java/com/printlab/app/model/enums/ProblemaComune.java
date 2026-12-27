package com.printlab.app.model.enums;

/**
 * Problema comune di stampa 3D selezionabile dall'utente per invocare la diagnosi LLM (RF-14).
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

    public String getEtichetta() {
        return etichetta;
    }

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
