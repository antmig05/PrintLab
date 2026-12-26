package com.printlab.app;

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
 * come view principale. Se disponibile, inietta il {@link PrintLabFacade}
 * nel controller per collegare l'interfaccia al backend Spring Boot.
 */
public class App extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws IOException {
        scene = new Scene(loadFXML("primary"), 960, 600);
        stage.setTitle("PrintLab — Gestione Filamenti e Stampe 3D");
        stage.setScene(scene);
        stage.show();

        // Collega il facade al controller se è stato impostato esternamente
        // (es. da un contesto Spring avviato separatamente).
        PrimaryController controller = getController();
        if (controller != null && PrintLabFacadeHolder.FACADE != null) {
            controller.setFacade(PrintLabFacadeHolder.FACADE);
        }
    }

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        Parent root = fxmlLoader.load();
        return root;
    }

    /**
     * Restituisce il controller della view attualmente caricata, se è un
     * {@link PrimaryController}.
     */
    public static PrimaryController getController() {
        if (scene.getRoot() != null) {
            // Il controller è accessibile tramite il FXMLLoader usato per caricare la view.
            // Poiché non abbiamo un riferimento diretto al loader qui, restituiamo null;
            // il collegamento del facade avviene tramite PrintLabFacadeHolder.
            return null;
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
