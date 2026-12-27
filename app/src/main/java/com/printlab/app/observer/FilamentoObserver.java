package com.printlab.app.observer;

/**
 * Interfaccia osservatore client-side del pattern Observer per le notifiche di modifica
 * su una bobina di filamento (RB-4, RF-12, RF-13).
 */
@FunctionalInterface
public interface FilamentoObserver {

    void aggiorna(FilamentoEvent evento);
}
