package com.printlab.model.enums;

/**
 * Problema comune di stampa 3D selezionabile dall'utente per invocare la diagnosi LLM.
 * <p>
 * Contiene esattamente gli <b>8 valori</b> previsti da RF-14.
 * <b>Distinto</b> da {@link EsitoStampa} (che ha 9 valori).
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

    @Override
    public String toString() {
        return etichetta;
    }
}
