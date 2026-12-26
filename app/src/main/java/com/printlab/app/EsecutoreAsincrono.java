package com.printlab.app;

import javafx.concurrent.Task;

import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Utility per eseguire operazioni bloccanti (es. chiamate HTTP) tramite
 * {@link Task} di JavaFX su un thread daemon separato, evitando di bloccare
 * l'interfaccia utente.
 * <p>
 * I callback {@code onSuccess} e {@code onError} sono registrati su
 * {@code setOnSucceeded} e {@code setOnFailed}, quindi vengono eseguiti
 * automaticamente sul JavaFX Application Thread.
 */
public final class EsecutoreAsincrono {

    private static final ExecutorService ESECUTORE = Executors.newCachedThreadPool(new java.util.concurrent.ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "printlab-async");
            t.setDaemon(true);
            return t;
        }
    });

    private EsecutoreAsincrono() {
        // classe utilitaria, non instanziabile
    }

    /**
     * Esegue {@code lavoro} in un {@link Task} su un thread in background e,
     * al termine, invoca {@code onSuccess} con il risultato oppure
     * {@code onError} con il messaggio di errore sul JavaFX Application Thread.
     *
     * @param lavoro    operazione da eseguire in background (non {@code null})
     * @param onSuccess callback invocato con il risultato (non {@code null})
     * @param onError   callback invocato con il messaggio di errore (non {@code null})
     * @param <T>       tipo del risultato
     */
    public static <T> void esegui(final Callable<T> lavoro,
                                  final Consumer<T> onSuccess,
                                  final Consumer<String> onError) {
        final Task<T> task = new Task<T>() {
            @Override
            protected T call() throws Exception {
                return lavoro.call();
            }
        };

        task.setOnSucceeded(event -> onSuccess.accept(task.getValue()));

        task.setOnFailed(event -> {
            Throwable ex = task.getException();
            String msg;
            if (ex instanceof ServizioException) {
                msg = ex.getMessage();
            } else if (ex instanceof IOException) {
                msg = "Servizio non raggiungibile: verificare che il backend sia in esecuzione";
            } else {
                msg = (ex != null && ex.getMessage() != null)
                        ? ex.getMessage()
                        : "Errore sconosciuto";
            }
            onError.accept(msg);
        });

        ESECUTORE.submit(task);
    }
}
