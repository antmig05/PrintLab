package com.printlab.validation.context;

import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * DTO che trasporta tutti i dati necessari alla validazione della catena di
 * responsabilit&agrave; (RB-1, RB-2, RB-3, RB-4) prima del salvataggio di una stampa.
 * <p>
 * Il contesto viene popolato dal service prima di eseguire la catena e viene
 * mutato dagli handler: in particolare {@code Rb1Handler} aggiorna i campi
 * {@code peso_residuo}, {@code peso_consumato_totale} e {@code percentuale_utilizzo}
 * dei filamenti associati.
 *
 * @see com.printlab.validation.handler.ValidationHandler
 * @see com.printlab.validation.chain.ValidationChain
 */
public class ValidationContext {

    /** Stampa da registrare (l'id pu&ograve; essere {@code null} in fase di creazione). */
    private Stampa3D stampa;

    /** Consumo di filamento richiesto per ogni bobina associata alla stampa. */
    private final List<FilamentoConsumo> consumi = new ArrayList<>();

    /** Filamenti recuperati dal database, indicizzati per id (usati per lettura e aggiornamento). */
    private final Map<Long, Filamento> filamenti = new LinkedHashMap<>();

    /** Esito della validazione: impostato a {@code true} solo se tutta la catena passa. */
    private boolean validato;

    /** Messaggio di errore in caso di fallimento (popolato da {@link ValidationException}). */
    private String messaggioErrore;

    /** Codice HTTP associato all'errore (422 per RB-2, 409 per RB-3, ecc.). */
    private Integer codiceHttpErrore;

    /** Id dei filamenti il cui residuo &egrave; sceso sotto la soglia di allarme (RB-4). */
    private final List<Long> filamentiSottoSoglia = new ArrayList<>();

    public ValidationContext() {
    }

    public ValidationContext(Stampa3D stampa) {
        this.stampa = stampa;
    }

    // ----------------------------------------------------------------------
    // Accessori stampa
    // ----------------------------------------------------------------------

    public Stampa3D getStampa() {
        return stampa;
    }

    public void setStampa(Stampa3D stampa) {
        this.stampa = stampa;
    }

    // ----------------------------------------------------------------------
    // Consumi filamento
    // ----------------------------------------------------------------------

    /**
     * Aggiunge un consumo filamento al contesto.
     *
     * @param idFilamento     id della bobina utilizzata
     * @param pesoConsumato   peso richiesto per tale bobina (grammi)
     * @return questo contesto (per chiamate concatenate)
     */
    public ValidationContext aggiungiConsumo(Long idFilamento, BigDecimal pesoConsumato) {
        Objects.requireNonNull(idFilamento, "idFilamento non pu&ograve; essere null");
        Objects.requireNonNull(pesoConsumato, "pesoConsumato non pu&ograve; essere null");
        consumi.add(new FilamentoConsumo(idFilamento, pesoConsumato));
        return this;
    }

    public List<FilamentoConsumo> getConsumi() {
        return List.copyOf(consumi);
    }

    // ----------------------------------------------------------------------
    // Filamenti associati (recuperati dal DB)
    // ----------------------------------------------------------------------

    /**
     * Associa un filamento recuperato dal database al contesto.
     *
     * @param filamento filamento da registrare
     * @return questo contesto (per chiamate concatenate)
     */
    public ValidationContext associaFilamento(Filamento filamento) {
        Objects.requireNonNull(filamento, "filamento non pu&ograve; essere null");
        filamenti.put(filamento.getId(), filamento);
        return this;
    }

    public Map<Long, Filamento> getFilamenti() {
        return Map.copyOf(filamenti);
    }

    /**
     * Restituisce il filamento associato per id, o {@code null} se non presente.
     *
     * @param idFilamento id della bobina cercata
     * @return filamento associato o {@code null}
     */
    public Filamento getFilamento(Long idFilamento) {
        return filamenti.get(idFilamento);
    }

    // ----------------------------------------------------------------------
    // Allarme soglia RB-4
    // ----------------------------------------------------------------------

    /**
     * Registra un filamento il cui residuo &egrave; sceso sotto la soglia di allarme.
     * Utilizzato da {@link Rb4Handler} per tracciare le bobine da notificare
     * tramite {@code ObservationManager} (Fase 4 - pattern Observer).
     *
     * @param idFilamento id della bobina sotto soglia
     */
    public void aggiungiFilamentoSottoSoglia(Long idFilamento) {
        Objects.requireNonNull(idFilamento, "idFilamento non pu&ograve; essere null");
        filamentiSottoSoglia.add(idFilamento);
    }

    /**
     * Restituisce gli id dei filamenti il cui residuo &egrave; sceso sotto la soglia
     * di allarme (RB-4).
     *
     * @return lista degli id sotto soglia (mai {@code null})
     */
    public List<Long> getFilamentiSottoSoglia() {
        return List.copyOf(filamentiSottoSoglia);
    }

    // ----------------------------------------------------------------------
    // Esito validazione
    // ----------------------------------------------------------------------

    public boolean isValidato() {
        return validato;
    }

    public void setValidato(boolean validato) {
        this.validato = validato;
    }

    public String getMessaggioErrore() {
        return messaggioErrore;
    }

    public void setMessaggioErrore(String messaggioErrore) {
        this.messaggioErrore = messaggioErrore;
    }

    public Integer getCodiceHttpErrore() {
        return codiceHttpErrore;
    }

    public void setCodiceHttpErrore(Integer codiceHttpErrore) {
        this.codiceHttpErrore = codiceHttpErrore;
    }

    // ----------------------------------------------------------------------
    // Calcoli di sintesi utili agli handler
    // ----------------------------------------------------------------------

    /**
     * Restituisce la somma di tutti i pesi consumati richiesti nelle associazioni.
     *
     * @return totale peso consumato richiesto, o {@code BigDecimal.ZERO} se nessun consumo
     */
    public BigDecimal getTotalePesoConsumato() {
        BigDecimal totale = BigDecimal.ZERO;
        for (FilamentoConsumo consumo : consumi) {
            totale = totale.add(consumo.getPesoConsumato());
        }
        return totale;
    }

    /**
     * Restituisce la somma dei pesi originali delle bobine associate al contesto.
     *
     * @return totale peso originale delle bobine associate, o {@code BigDecimal.ZERO}
     */
    public BigDecimal getTotalePesoOriginaleAssociate() {
        BigDecimal totale = BigDecimal.ZERO;
        for (Filamento filamento : filamenti.values()) {
            if (filamento.getPesoOriginale() != null) {
                totale = totale.add(filamento.getPesoOriginale());
            }
        }
        return totale;
    }

    @Override
    public String toString() {
        return "ValidationContext{"
                + "stampa=" + stampa
                + ", consumi=" + consumi
                + ", filamenti=" + filamenti.keySet()
                + ", validato=" + validato
                + ", messaggioErrore='" + messaggioErrore + '\''
                + ", codiceHttpErrore=" + codiceHttpErrore
                + '}';
    }

    /**
     * DTO interno che rappresenta il consumo richiesto di una singola bobina
     * all'interno di una stampa.
     */
    public static class FilamentoConsumo {

        private Long idFilamento;
        private BigDecimal pesoConsumato;

        public FilamentoConsumo() {
        }

        public FilamentoConsumo(Long idFilamento, BigDecimal pesoConsumato) {
            this.idFilamento = idFilamento;
            this.pesoConsumato = pesoConsumato;
        }

        public Long getIdFilamento() {
            return idFilamento;
        }

        public void setIdFilamento(Long idFilamento) {
            this.idFilamento = idFilamento;
        }

        public BigDecimal getPesoConsumato() {
            return pesoConsumato;
        }

        public void setPesoConsumato(BigDecimal pesoConsumato) {
            this.pesoConsumato = pesoConsumato;
        }

        @Override
        public String toString() {
            return "FilamentoConsumo{idFilamento=" + idFilamento
                    + ", pesoConsumato=" + pesoConsumato + '}';
        }
    }
}
