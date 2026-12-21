package com.printlab.model.enums;

/**
 * Esito di una stampa 3D.
 * <p>
 * Contiene esattamente i <b>9 valori</b> previsti da SPEC.md / MODELLO_DATI.md.
 * <b>Distinto</b> da {@link ProblemaComune} (che ha 8 valori per RF-14).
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

    @Override
    public String toString() {
        return etichetta;
    }
}
