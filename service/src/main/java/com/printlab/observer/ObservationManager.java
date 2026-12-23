package com.printlab.observer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Objects;

/**
 * Gestore centralizzato (singleton, thread-safe) del pattern Observer per le
 * notifiche di livello basso filamento (RB-4).
 * <p>
 * Funzione: registro degli osservatori (controller UI S1, S2, S3) e
 * notifica degli eventi {@link FilamentoEvent} quando il peso residuo o la
 * soglia di allarme di una bobina viene modificata.
 * <p>
 * Le notifiche sono inviate a:
 * <ul>
 *   <li>gli osservatori registrati globalmente (ricevono tutti gli eventi);</li>
 *   <li>gli osservatori registrati per lo specifico {@code idFilamento}</li>
 * </ul>
 * cos&igrave; che ogni controller possa aggiornare soltanto gli indicatori
 * delle bobine di suo interesse.
 * <p>
 * La classe è thread-safe: tutte le strutture interne usano
 * {@link ConcurrentHashMap} e le liste di osservatori vengono copiate prima
 * dell'iterazione, evitando {@link ConcurrentModificationException} se un
 * osservatore si registra/deregistra durante una notifica.
 *
 * @see FilamentoObserver
 * @see FilamentoEvent
 */
public class ObservationManager {

    private static final ObservationManager INSTANCE = new ObservationManager(); //esiste una sola instanza di esso

    /** Osservatori globali (ricevono ogni notifica). */
    private final List<FilamentoObserver> globalObservers = new ArrayList<>(); //per l'interfaccia S1 con vista globale

    /** Osservatori registrati per id filamento. */
    private final Map<Long, List<FilamentoObserver>> observersByFilamento = new ConcurrentHashMap<>(); //per interfaccia S3 dove vado effettivamente a modifcare solo una singola bobina

    /**
     * Costruttore privato: la classe è un singleton, accedere tramite
     * {@link #getInstance()}.
     */
    private ObservationManager() {
    }

    /**
     * Restituisce l'istanza singleton del gestore.
     *
     * @return l'unica istanza di {@code ObservationManager}
     */
    public static ObservationManager getInstance() {
        return INSTANCE;
    }

    /**
     * Registra un osservatore globale: ricever&agrave; tutte le notifiche
     * pubblicate tramite {@link #notifyObservers(FilamentoEvent)}.
     *
     * @param observer osservatore da registrare (non {@code null})
     * @throws NullPointerException se {@code observer} è {@code null}
     */
    public void register(FilamentoObserver observer) {
        Objects.requireNonNull(observer, "observer non puo' essere null");
        synchronized (globalObservers) {
            if (!globalObservers.contains(observer)) {
                globalObservers.add(observer);
            }
        }
    }

    /**
     * Registra un osservatore per uno specifico filamento: ricever&agrave;
     * solo le notifiche relative a tale {@code idFilamento}.
     *
     * @param idFilamento id della bobina di interesse (non {@code null})
     * @param observer    osservatore da registrare (non {@code null})
     * @throws NullPointerException se uno degli argomenti è {@code null}
     */
    public void register(Long idFilamento, FilamentoObserver observer) {
        Objects.requireNonNull(idFilamento, "idFilamento non puo' essere null");
        Objects.requireNonNull(observer, "observer non puo' essere null");
        observersByFilamento.computeIfAbsent(idFilamento, k -> new ArrayList<>());
        List<FilamentoObserver> lista = observersByFilamento.get(idFilamento);
        synchronized (lista) {
            if (!lista.contains(observer)) {
                lista.add(observer);
            }
        }
    }

    /**
     * Deregistra un osservatore globale: non ricever&agrave; pi&ugrave; notifiche.
     *
     * @param observer osservatore da rimuovere (non {@code null})
     * @throws NullPointerException se {@code observer} è {@code null}
     */
    public void unregister(FilamentoObserver observer) {
        Objects.requireNonNull(observer, "observer non puo' essere null");
        synchronized (globalObservers) {
            globalObservers.remove(observer);
        }
        observersByFilamento.values().forEach(lista -> {
            synchronized (lista) {
                lista.remove(observer);
            }
        });
    }

    /**
     * Deregistra un osservatore per uno specifico filamento.
     *
     * @param idFilamento id della bobina (non {@code null})
     * @param observer    osservatore da rimuovere (non {@code null})
     * @throws NullPointerException se uno degli argomenti è {@code null}
     */
    public void unregister(Long idFilamento, FilamentoObserver observer) {
        Objects.requireNonNull(idFilamento, "idFilamento non puo' essere null");
        Objects.requireNonNull(observer, "observer non puo' essere null");
        List<FilamentoObserver> lista = observersByFilamento.get(idFilamento);
        if (lista != null) {
            synchronized (lista) {
                lista.remove(observer);
            }
        }
    }

    /**
     * Notifica tutti gli osservatori interessati all'evento fornito.
     * <p>
     * Vengono avvisati sia gli osservatori globali sia quelli registrati per
     * l' {@code idFilamento} dell'evento. Le liste vengono copiate prima
     * dell'iterazione per garantire thread-safety.
     *
     * @param evento evento da notificare (non {@code null})
     * @throws NullPointerException se {@code evento} è {@code null}
     */
    public void notifyObservers(FilamentoEvent evento) {
        Objects.requireNonNull(evento, "evento non puo' essere null");

        List<FilamentoObserver> daNotificare = new ArrayList<>();

        // Osservatori globali
        synchronized (globalObservers) {
            daNotificare.addAll(globalObservers);
        }

        // Osservatori specifici per il filamento dell'evento
        List<FilamentoObserver> specifici = observersByFilamento.get(evento.getIdFilamento());
        if (specifici != null) {
            synchronized (specifici) {
                daNotificare.addAll(specifici);
            }
        }

        for (FilamentoObserver observer : daNotificare) {
            try {
                observer.aggiorna(evento);
            } catch (RuntimeException e) {
                // Un osservatore che lancia un'eccezione non deve impedire
                // la notifica agli osservatori successivi.
                System.err.println("ObservationManager: errore nella notifica all'osservatore "
                        + observer.getClass().getName() + ": " + e.getMessage());
            }
        }
    }

    /**
     * Restituisce il numero di osservatori globali registrati.
     *
     * @return conteggio osservatori globali
     */
    public int sizeGlobal() {
        synchronized (globalObservers) {
            return globalObservers.size();
        }
    }

    /**
     * Restituisce il numero di osservatori registrati per un dato filamento.
     *
     * @param idFilamento id della bobina
     * @return conteggio osservatori per tale filamento, 0 se nessuno
     */
    public int sizePerFilamento(Long idFilamento) {
        Objects.requireNonNull(idFilamento, "idFilamento non puo' essere null");
        List<FilamentoObserver> lista = observersByFilamento.get(idFilamento);
        if (lista == null) {
            return 0;
        }
        synchronized (lista) {
            return lista.size();
        }
    }

    /**
     * Restituisce una copia non modificabile degli osservatori globali registrati.
     *
     * @return lista degli osservatori globali
     */
    public List<FilamentoObserver> getGlobalObservers() {
        synchronized (globalObservers) {
            return Collections.unmodifiableList(new ArrayList<>(globalObservers));
        }
    }

    /**
     * Rimuove tutti gli osservatori registrati (globali e per filamento).
     */
    public void clear() {
        synchronized (globalObservers) {
            globalObservers.clear();
        }
        observersByFilamento.clear();
    }

    @Override
    public String toString() {
        return "ObservationManager{"
                + "globalObservers=" + sizeGlobal()
                + ", filamentiMonitorati=" + observersByFilamento.size()
                + '}';
    }
}
