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
 * Carica la schermata {@code S1 – Panoramica Generale} ({@code primary.fxml})
 * come view principale, attiva il tema scuro {@link PrimerDark} di AtlantaFX
 * e applica il foglio di stile custom {@code styles.css}.
 * <p>
 * Se disponibile, inietta il {@link PrintLabFacade} nel controller per
 * collegare l'interfaccia al backend Spring Boot.
 */
public class App extends Application {

    private static Scene scene;
    private static FXMLLoader loader;

    @Override
    public void start(Stage stage) throws IOException {
        // Attivazione tema globale scuro AtlantaFX PrimerDark prima di creare la Scene
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());

        loader = new FXMLLoader(App.class.getResource("primary.fxml"));
        Parent root = loader.load();

        scene = new Scene(root, 1180, 720);
        scene.getStylesheets().add(
                App.class.getResource("/com/printlab/app/styles.css").toExternalForm());

        stage.setTitle("PrintLab — Gestione Filamenti e Stampe 3D");
        stage.setScene(scene);
        stage.setMinWidth(960);
        stage.setMinHeight(600);
        stage.show();

        // Collega il facade al controller se è stato impostato esternamente
        // (es. da un contesto Spring avviato separatamente).
        PrimaryController controller = getController();
        if (controller != null && PrintLabFacadeHolder.FACADE != null) {
            controller.setFacade(PrintLabFacadeHolder.FACADE);
        }
    }

    static void setRoot(String fxml) throws IOException {
        loader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        scene.setRoot(loader.load());
    }

    /**
     * Cambia view e restituisce il controller caricato, per permettere
     * l'iniezione di dipendenze (es. {@link PrintLabFacade}) tra schermate.
     */
    static <T> T setRootAndGetController(String fxml) throws IOException {
        loader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        Parent root = loader.load();
        scene.setRoot(root);
        return loader.getController();
    }

    /**
     * Restituisce il controller della view attualmente caricata.
     */
    public static PrimaryController getController() {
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
