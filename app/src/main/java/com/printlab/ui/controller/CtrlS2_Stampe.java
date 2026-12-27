package com.printlab.ui.controller;

import com.printlab.app.model.Filamento;
import com.printlab.app.observer.FilamentoEvent;
import com.printlab.app.observer.FilamentoObserver;
import com.printlab.app.observer.ObservationManager;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller S2 - Aggiungi Stampa / Visualizza Stampe.
 * <p>
 * Osservatore {@code globale}: durante la registrazione di una stampa che
 * consuma filamento da una o più bobine, riceve le notifiche di aggiornamento
 * di {@code peso_residuo} e aggiorna gli indicatori visivi associati (RB-4).
 * </p>
 *
 * @see FilamentoObserver
 * @see ObservationManager
 * @see StatoIndicatore
 */
public class CtrlS2_Stampe implements FilamentoObserver {

    private final Map<Long, StatoIndicatore> indicatori = new HashMap<>();
    private final Map<Long, Filamento> filamenti = new HashMap<>();

    public CtrlS2_Stampe() {
        registrati();
    }

    public void registrati() {
        ObservationManager.getInstance().register(this);
    }

    public void deregistrati() {
        ObservationManager.getInstance().unregister(this);
    }

    public void aggiornaFilamento(Filamento filamento) {
        filamenti.put(filamento.getId(), filamento);
        indicatori.put(filamento.getId(), calcolaStato(filamento));
    }

    @Override
    public void aggiorna(FilamentoEvent evento) {
        Filamento filamento = filamenti.get(evento.getIdFilamento());
        StatoIndicatore stato = filamento != null ? calcolaStato(filamento) : StatoIndicatore.VERDE;
        indicatori.put(evento.getIdFilamento(), stato);

        System.out.printf(
            "[S2 Stampe] id=%s nome=%s campo=%s vecchio=%s nuovo=%s -> %s%n",
            evento.getIdFilamento(), evento.getNomeFilamento(),
            evento.getCampoModificato(), evento.getValoreVecchio(),
            evento.getValoreNuovo(), stato
        );
    }

    public StatoIndicatore getStato(Long idFilamento) {
        return indicatori.getOrDefault(idFilamento, StatoIndicatore.VERDE);
    }

    public Map<Long, StatoIndicatore> getTuttiGliStati() {
        return Map.copyOf(indicatori);
    }

    private static StatoIndicatore calcolaStato(Filamento filamento) {
        if (filamento.isSottoSogliaAllarme()) {
            return StatoIndicatore.ROSSO;
        }
        if (filamento.isSottoTrentaPercento()) {
            return StatoIndicatore.GIALLO;
        }
        return StatoIndicatore.VERDE;
    }


}
