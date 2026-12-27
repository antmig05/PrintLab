package com.printlab.app.observer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestore centralizzato client-side (singleton, thread-safe) del pattern Observer
 * per i controller JavaFX (S1, S2, S3).
 */
public class ObservationManager {

    private static final ObservationManager INSTANCE = new ObservationManager();

    private final List<FilamentoObserver> globalObservers = new ArrayList<>();
    private final Map<Long, List<FilamentoObserver>> observersByFilamento = new ConcurrentHashMap<>();

    private ObservationManager() {
    }

    public static ObservationManager getInstance() {
        return INSTANCE;
    }

    public void register(FilamentoObserver observer) {
        Objects.requireNonNull(observer, "observer non puo' essere null");
        synchronized (globalObservers) {
            if (!globalObservers.contains(observer)) {
                globalObservers.add(observer);
            }
        }
    }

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

    public void notifyObservers(FilamentoEvent evento) {
        Objects.requireNonNull(evento, "evento non puo' essere null");

        List<FilamentoObserver> daNotificare = new ArrayList<>();

        synchronized (globalObservers) {
            daNotificare.addAll(globalObservers);
        }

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
                System.err.println("ObservationManager: errore nella notifica all'osservatore "
                        + observer.getClass().getName() + ": " + e.getMessage());
            }
        }
    }

    public int sizeGlobal() {
        synchronized (globalObservers) {
            return globalObservers.size();
        }
    }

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

    public List<FilamentoObserver> getGlobalObservers() {
        synchronized (globalObservers) {
            return Collections.unmodifiableList(new ArrayList<>(globalObservers));
        }
    }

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
