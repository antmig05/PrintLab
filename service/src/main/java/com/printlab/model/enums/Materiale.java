package com.printlab.model.enums;

/**
 * Tipo di materiale del filamento (bobina).
 * Valori coerenti con {@code MODELLO_DATI.md} (ENUM 'PLA','ABS','PETG','TPU','PVA','Other').
 * Utilizzato anche per il raggruppamento consumi per materiale (RB-5).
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

    public String getEtichetta() {
        return etichetta;
    }

    @Override
    public String toString() {
        return etichetta;
    }
}
