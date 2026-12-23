package com.printlab.ui.controller;

import com.printlab.model.Filamento;
import com.printlab.observer.FilamentoEvent;
import com.printlab.observer.FilamentoObserver;
import com.printlab.observer.ObservationManager;
import java.math.BigDecimal;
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
        StatoIndicatore stato;
        if (filamento != null) {
            stato = calcolaStato(filamento);
        } else {
            stato = stimaDaEvento(evento);
        }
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

    private static StatoIndicatore stimaDaEvento(FilamentoEvent evento) {
        Object nuovo = evento.getValoreNuovo();
        if (nuovo == null) {
            return StatoIndicatore.VERDE;
        }
        try {
            BigDecimal valore = new BigDecimal(nuovo.toString());
            if (valore.compareTo(BigDecimal.ZERO) <= 0) {
                return StatoIndicatore.ROSSO;
            }
        } catch (NumberFormatException ignored) {
        }
        return StatoIndicatore.GIALLO;
    }
}
