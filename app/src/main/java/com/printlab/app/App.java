package com.printlab.app;

import atlantafx.base.theme.PrimerDark;
import com.printlab.facade.PrintLabFacade;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX App — classe principale dell'applicazione PrintLab.
 * <p>
 * Carica la schermata {@code S1 – Panoramica Generale} ({@code s1.fxml})
 * come view principale, attiva il tema scuro {@link PrimerDark} di AtlantaFX
 * e applica il foglio di stile custom {@code styles.css}.
 * <p>
 * Se disponibile, inietta il {@link PrintLabFacade} nel controller di S1
 * per collegare l'interfaccia al backend Spring Boot.
 *
 * @see PrintLabFacade
 * @see S1Controller
 */
public class App extends Application {

    private static Scene scene;
    private static FXMLLoader loader;

    @Override
    public void start(Stage stage) throws IOException {
        // Attivazione tema globale scuro AtlantaFX PrimerDark prima di creare la Scene
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());

        loader = new FXMLLoader(App.class.getResource("s1.fxml"));
        Parent root = loader.load();

        scene = new Scene(root, 1180, 720);
        scene.getStylesheets().add(
                App.class.getResource("/com/printlab/app/styles.css").toExternalForm());

        stage.setTitle("PrintLab — Gestione Filamenti e Stampe 3D");
        stage.setScene(scene);
        stage.setMinWidth(960);
        stage.setMinHeight(600);
        stage.show();

        // Collega il facade al controller di S1 se è stato impostato esternamente
        // (es. da un contesto Spring avviato separatamente).
        Object ctrl = getController();
        if (ctrl instanceof S1Controller && PrintLabFacadeHolder.FACADE != null) {
            ((S1Controller) ctrl).setFacade(PrintLabFacadeHolder.FACADE);
        }
    }

    /**
     * Cambia view (metodo di compatibilità per i controller).
     *
     * @param fxml nome del file FXML senza estensione (es. "s1", "s2", "s3")
     * @throws IOException se il file FXML non può essere caricato
     */
    static void setRoot(String fxml) throws IOException {
        loader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        scene.setRoot(loader.load());
    }

    /**
     * Cambia view e restituisce il controller caricato, per permettere
     * l'iniezione di dipendenze (es. {@link PrintLabFacade}) tra schermate.
     *
     * @param fxml nome del file FXML senza estensione (es. "s1", "s2", "s3")
     * @param <T>  tipo del controller
     * @return il controller della view caricata
     * @throws IOException se il file FXML non può essere caricato
     */
    static <T> T setRootAndGetController(String fxml) throws IOException {
        loader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        Parent root = loader.load();
        scene.setRoot(root);
        return loader.getController();
    }

    /**
     * Restituisce il controller della view attualmente caricata.
     *
     * @return controller della view attiva, o {@code null} se nessuna view è caricata
     */
    public static Object getController() {
        if (loader != null) {
            return loader.getController();
        }
        return null;
    }

    public static void main(String[] args) {
        launch();
    }

    /**
     * Holder opzionale per il {@link PrintLabFacade} proveniente dal backend Spring.
     * Può essere popolato da un contesto Spring esterno prima del lancio della UI.
     */
    public static final class PrintLabFacadeHolder {
        public static PrintLabFacade FACADE;
    }
}
