package com.printlab.observer;

/**
 * Interfaccia osservatore del pattern Observer per le notifiche di modifica
 * su una bobina di filamento (RB-4, RF-12, RF-13).
 * <p>
 * I controller UI (S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine) implementano
 * questa interfaccia per ricevere gli eventi pubblicati da
 * {@link ObservationManager} quando cambia {@code peso_residuo} o
 * {@code soglia_allarme} e aggiornare gli indicatori visivi
 * (rosso &lt; soglia, giallo &lt; 30%, verde ok).
 *
 * @see FilamentoEvent
 * @see ObservationManager
 */
@FunctionalInterface
public interface FilamentoObserver {

    /**
     * Riceve una notifica di modifica su una bobina di filamento.
     *
     * @param evento evento contenente id bobina, campo modificato, vecchio e nuovo valore
     *               (mai {@code null})
     */
    void aggiorna(FilamentoEvent evento);
}
