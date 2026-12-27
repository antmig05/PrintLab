package com.printlab.ui.controller;

import com.printlab.app.model.Filamento;
import com.printlab.app.observer.FilamentoEvent;
import com.printlab.app.observer.FilamentoObserver;
import com.printlab.app.observer.ObservationManager;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller S1 - Panoramica Generale.
 * <p>
 * Osservatore {@code globale}: riceve le notifiche di cambiamento per
 * <b>tutti</b> i filamenti e aggiorna gli indicatori visivi della tabella
 * riassuntiva (RB-4).
 * <p>
 * I filamenti vanno registrati localmente tramite {@link #aggiornaFilamento(Filamento)}
 * cosicché, all'arrivo di un evento, il controller possa calcolare lo stato
 * esatto dell'indicatore (ROSSO / GIALLO / VERDE) usando i dati completi
 * della bobina (soglia allarme, peso originale).
 * </p>
 *
 * @see FilamentoObserver
 * @see ObservationManager
 * @see StatoIndicatore
 */
public class CtrlS1_Panoramica implements FilamentoObserver {

    /** id filamento -> ultimo stato indicatore calcolato. */
    private final Map<Long, StatoIndicatore> indicatori = new HashMap<>();

    /** id filamento -> oggetto filamento completo (per calcolo stato indicatore). */
    private final Map<Long, Filamento> filamenti = new HashMap<>();

    public CtrlS1_Panoramica() {
        registrati();
    }

    /**
     * Registra questo controller come osservatore {@code globale} su
     * {@link ObservationManager}. Riceverà tutte le notifiche di cambio
     * peso_residuo / soglia_allarme per qualsiasi bobina.
     */
    public void registrati() {
        ObservationManager.getInstance().register(this);
    }

    /**
     * Deregistra questo controller da {@link ObservationManager}.
     */
    public void deregistrati() {
        ObservationManager.getInstance().unregister(this);
    }

    /**
     * Popola la copia locale dei filamenti usata per calcolare lo stato
     * dell'indicatore. Da chiamare quando la schermata S1 carica i dati
     * (es. tramite {@code PrintLabFacade.caricaFilamenti()}).
     *
     * @param filamento filamento da tenere in memoria locale (non {@code null})
     */
    public void aggiornaFilamento(Filamento filamento) {
        filamenti.put(filamento.getId(), filamento);
        indicatori.put(filamento.getId(), calcolaStato(filamento));
    }

    /**
     * Riceve una notifica di modifica da {@link ObservationManager}.
     * Aggiorna lo stato indicatore del filamento interessato.
     *
     * @param evento evento di modifica (mai {@code null})
     */
    @Override
    public void aggiorna(FilamentoEvent evento) {
        Filamento filamento = filamenti.get(evento.getIdFilamento());
        StatoIndicatore stato = filamento != null ? calcolaStato(filamento) : StatoIndicatore.VERDE;
        indicatori.put(evento.getIdFilamento(), stato);

        System.out.printf(
            "[S1 Panoramica] id=%s nome=%s campo=%s vecchio=%s nuovo=%s -> %s%n",
            evento.getIdFilamento(), evento.getNomeFilamento(),
            evento.getCampoModificato(), evento.getValoreVecchio(),
            evento.getValoreNuovo(), stato
        );
    }

    /**
     * Restituisce l'ultimo stato indicatore noto per un filamento.
     *
     * @param idFilamento id della bobina
     * @return stato indicatore, {@code VERDE} se non ancora noto
     */
    public StatoIndicatore getStato(Long idFilamento) {
        return indicatori.getOrDefault(idFilamento, StatoIndicatore.VERDE);
    }

    /**
     * Restituisce una copia non modificabile degli stati indicatore attuali.
     */
    public Map<Long, StatoIndicatore> getTuttiGliStati() {
        return Map.copyOf(indicatori);
    }

    // ------------------------------------------------------------------
    // Logica indicatori (RB-4)
    // ------------------------------------------------------------------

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
