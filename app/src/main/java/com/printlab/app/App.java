package com.printlab.app;

import atlantafx.base.theme.PrimerDark;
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
 * Ogni controller crea autonomamente la propria istanza di
 * {@link PrintLabClient} per comunicare con il backend Spring Boot tramite
 * chiamate REST (pattern client-server puro).
 *
 * @see PrintLabClient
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
     * l'iniezione di dipendenze tra schermate (es. pre-selezione bobina).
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

    public static void main(String[] args) {
        launch();
    }
}
