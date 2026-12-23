package com.printlab.ui.controller;

import com.printlab.model.Filamento;
import com.printlab.observer.FilamentoEvent;
import com.printlab.observer.FilamentoObserver;
import com.printlab.observer.ObservationManager;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Controller S3 - Dettaglio Bobine.
 * <p>
 * Osservatore {@code per-filamento}: si registra su {@link ObservationManager}
 * per uno specifico {@code idFilamento} e riceve le notifiche solo per quella
 * bobina. Agiorna l'indicatore visivo della scheda di dettaglio (RB-4).
 * </p>
 *
 * @see FilamentoObserver
 * @see ObservationManager
 * @see StatoIndicatore
 */
public class CtrlS3_DettaglioBobine implements FilamentoObserver {

    private final Long idFilamento;
    private StatoIndicatore stato = StatoIndicatore.VERDE;
    private Filamento filamento;

    /**
     * Crea il controller per il dettaglio di una bobina e lo registra come
     * osservatore per-filamento su {@link ObservationManager}.
     *
     * @param idFilamento id della bobina di cui questo controller si occupa
     *                    (non {@code null})
     */
    public CtrlS3_DettaglioBobine(Long idFilamento) {
        this.idFilamento = Objects.requireNonNull(idFilamento, "idFilamento non puo' essere null");
        registrati();
    }

    public void registrati() {
        ObservationManager.getInstance().register(idFilamento, this);
    }

    public void deregistrati() {
        ObservationManager.getInstance().unregister(idFilamento, this);
    }

    public void aggiornaFilamento(Filamento filamento) {
        this.filamento = filamento;
        this.stato = calcolaStato(filamento);
    }

    /**
     * Riceve una notifica solo se riguarda il filamento di interesse di questo
     * controller (garantito da {@link ObservationManager} che filtra per
     * {@code idFilamento}).
     *
     * @param evento evento di modifica (mai {@code null})
     */
    @Override
    public void aggiorna(FilamentoEvent evento) {
        if (!Objects.equals(evento.getIdFilamento(), idFilamento)) {
            // Difensivo: non dovrebbe mai accadere perché ObservationManager
            // filtra già per idFilamento, ma lo verifichiamo per sicurezza.
            return;
        }

        if (filamento != null) {
            this.stato = calcolaStato(filamento);
        } else {
            this.stato = stimaDaEvento(evento);
        }

        System.out.printf(
            "[S3 Dettaglio id=%s] campo=%s vecchio=%s nuovo=%s -> %s%n",
            evento.getIdFilamento(), evento.getCampoModificato(),
            evento.getValoreVecchio(), evento.getValoreNuovo(), stato
        );
    }

    public Long getIdFilamento() {
        return idFilamento;
    }

    public StatoIndicatore getStato() {
        return stato;
    }

    public Filamento getFilamento() {
        return filamento;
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
