package com.printlab.model.observable;

import com.printlab.model.Filamento;
import com.printlab.model.enums.Materiale;
import com.printlab.observer.FilamentoEvent;
import com.printlab.observer.ObservationManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Wrapper (Subject del pattern Observer) attorno all'entita' {@link Filamento}.
 * <p>
 * Espone gli stessi campi di {@link Filamento} ma, quando {@code peso_residuo}
 * o {@code soglia_allarme} vengono modificati, pubblica un
 * {@link FilamentoEvent} tramite {@link ObservationManager} cosicche' i
 * controller UI (S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine) possano
 * aggiornare gli indicatori visivi previsti da RB-4:
 * <ul>
 *   <li>ROSSO se {@code peso_residuo < soglia_allarme}</li>
 *   <li>GIALLO se {@code peso_residuo < 30% * peso_originale}</li>
 *   <li>VERDE altrimenti</li>
 * </ul>
 * <p>
 * Non e' un'entita' JPA: e' un view-model temporaneo usato dal service layer
 * per propagare le notifiche di cambiamento senza che il backend debba
 * conoscere i controller UI. L'entita' JPA sottostante resta accessibile
 * tramite {@link #getFilamento()} per la persistenza su repository.
 *
 * @see Filamento
 * @see FilamentoEvent
 * @see ObservationManager
 */
public class FilamentoObservable {

    private final Filamento filamento;

    /**
     * Avvolge l'entita' {@link Filamento} fornita.
     *
     * @param filamento entita' da avvolgere (non {@code null})
     * @throws NullPointerException se {@code filamento} e' {@code null}
     */
    public FilamentoObservable(Filamento filamento) {
        this.filamento = Objects.requireNonNull(filamento, "filamento non puo' essere null");
    }

    // ------------------------------------------------------------------
    // Getter (delega all'entita' sottostante)
    // ------------------------------------------------------------------

    public Long getId() {
        return filamento.getId();
    }

    public String getNome() {
        return filamento.getNome();
    }

    public String getMarca() {
        return filamento.getMarca();
    }

    public String getColore() {
        return filamento.getColore();
    }

    public Materiale getMateriale() {
        return filamento.getMateriale();
    }

    public BigDecimal getPesoOriginale() {
        return filamento.getPesoOriginale();
    }

    public BigDecimal getPesoResiduo() {
        return filamento.getPesoResiduo();
    }

    public BigDecimal getPesoConsumatoTotale() {
        return filamento.getPesoConsumatoTotale();
    }

    public BigDecimal getPercentualeUtilizzo() {
        return filamento.getPercentualeUtilizzo();
    }

    public BigDecimal getSogliaAllarme() {
        return filamento.getSogliaAllarme();
    }

    public LocalDateTime getDataCreazione() {
        return filamento.getDataCreazione();
    }

    public LocalDateTime getUltimaModifica() {
        return filamento.getUltimaModifica();
    }

    // ------------------------------------------------------------------
    // Setter con notifica Observer per peso_residuo e soglia_allarme (RB-4)
    // ------------------------------------------------------------------

    /**
     * Imposta il peso residuo e, se il valore e' effettivamente cambiato,
     * notifica gli osservatori registrati tramite {@link ObservationManager}.
     *
     * @param pesoResiduo nuovo valore del peso residuo (non {@code null})
     */
    public void setPesoResiduo(BigDecimal pesoResiduo) {
        Objects.requireNonNull(pesoResiduo, "pesoResiduo non puo' essere null");
        BigDecimal vecchioValore = filamento.getPesoResiduo();
        if (Objects.equals(vecchioValore, pesoResiduo)) {
            return; // nessun cambiamento effettivo, niente notifica
        }
        filamento.setPesoResiduo(pesoResiduo);
        notificaModifica("peso_residuo", vecchioValore, pesoResiduo,
                FilamentoEvent.TipoModifica.PESO_RESIDUO);
    }

    /**
     * Imposta la soglia di allarme e, se il valore e' effettivamente cambiato,
     * notifica gli osservatori registrati tramite {@link ObservationManager}.
     *
     * @param sogliaAllarme nuovo valore della soglia di allarme (non {@code null})
     */
    public void setSogliaAllarme(BigDecimal sogliaAllarme) {
        Objects.requireNonNull(sogliaAllarme, "sogliaAllarme non puo' essere null");
        BigDecimal vecchioValore = filamento.getSogliaAllarme();
        if (Objects.equals(vecchioValore, sogliaAllarme)) {
            return; // nessun cambiamento effettivo, niente notifica
        }
        filamento.setSogliaAllarme(sogliaAllarme);
        notificaModifica("soglia_allarme", vecchioValore, sogliaAllarme,
                FilamentoEvent.TipoModifica.SOGLIA_ALLARME);
    }

    // ------------------------------------------------------------------
    // Setter senza notifica per gli altri campi
    // ------------------------------------------------------------------

    public void setId(Long id) {
        filamento.setId(id);
    }

    public void setNome(String nome) {
        filamento.setNome(nome);
    }

    public void setMarca(String marca) {
        filamento.setMarca(marca);
    }

    public void setColore(String colore) {
        filamento.setColore(colore);
    }

    public void setMateriale(Materiale materiale) {
        filamento.setMateriale(materiale);
    }

    public void setPesoOriginale(BigDecimal pesoOriginale) {
        filamento.setPesoOriginale(pesoOriginale);
    }

    public void setPesoConsumatoTotale(BigDecimal pesoConsumatoTotale) {
        filamento.setPesoConsumatoTotale(pesoConsumatoTotale);
    }

    public void setPercentualeUtilizzo(BigDecimal percentualeUtilizzo) {
        filamento.setPercentualeUtilizzo(percentualeUtilizzo);
    }

    public void setDataCreazione(LocalDateTime dataCreazione) {
        filamento.setDataCreazione(dataCreazione);
    }

    public void setUltimaModifica(LocalDateTime ultimaModifica) {
        filamento.setUltimaModifica(ultimaModifica);
    }

    // ------------------------------------------------------------------
    // Metodi di supporto
    // ------------------------------------------------------------------

    /**
     * Restituisce l'entita' JPA {@link Filamento} sottostante, utile per la
     * persistenza tramite {@link com.printlab.repository.FilamentoRepository}.
     *
     * @return entita' filamento avvolta (mai {@code null})
     */
    public Filamento getFilamento() {
        return filamento;
    }

    /**
     * Restituisce {@code true} se il residuo e' sotto la soglia di allarme
     * (RB-4), delegando al calcolo dell'entita' sottostante.
     *
     * @return {@code true} se sotto soglia
     */
    public boolean isSottoSogliaAllarme() {
        return filamento.isSottoSogliaAllarme();
    }

    /**
     * Restituisce lo stato dell'indicatore visivo della bobina
     * (ROSSO / GIALLO / VERDE), delegando all'entita' sottostante.
     *
     * @return stato indicatore (mai {@code null})
     * @see Filamento#getStatoIndicatore()
     */
    public String getStatoIndicatore() {
        return filamento.getStatoIndicatore();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FilamentoObservable that = (FilamentoObservable) o;
        return Objects.equals(filamento, that.filamento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(filamento);
    }

    @Override
    public String toString() {
        return "FilamentoObservable{"
                + "filamento=" + filamento
                + '}';
    }

    // ------------------------------------------------------------------
    // Notifica Observer
    // ------------------------------------------------------------------

    private void notificaModifica(String campoModificato,
                                  Object valoreVecchio,
                                  Object valoreNuovo,
                                  FilamentoEvent.TipoModifica tipoModifica) {
        FilamentoEvent evento = new FilamentoEvent(
                filamento.getId(),
                filamento.getNome(),
                tipoModifica,
                campoModificato,
                valoreVecchio,
                valoreNuovo
        );
        ObservationManager.getInstance().notifyObservers(evento);
    }
}
