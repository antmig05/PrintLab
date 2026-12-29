package com.printlab.app.model.enums;

/**
 * Tipo di materiale del filamento (modello client-side).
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
