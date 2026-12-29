package com.printlab.app;

import com.printlab.app.model.Filamento;
import atlantafx.base.theme.PrimerDark;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Map;

/**
 * JavaFX App — classe principale dell'applicazione PrintLab.
 * <p>
 * Adotta una <b>shell layout</b>: la {@code top} della {@link BorderPane}
 * contiene la navbar di navigazione (sempre visibile, mai ricreata), mentre
 * la {@code center} ospita il contenuto delle schermate S1/S2/S3 che viene
 * sostituito a ogni navigazione. In questo modo la navbar resta sempre
 * fissa al centro e non si sposta quando si cambia schermata.
 * <p>
 * Ogni controller crea autonomamente la propria istanza di
 * {@link PrintLabClient} per comunicare con il backend Spring Boot tramite
 * chiamate REST (pattern client-server puro).
 *
 * @see PrintLabClient
 * @see S1Controller
 * @see S2Controller
 * @see S3Controller
 */
public class App extends Application {

    private static Scene scene;
    private static BorderPane shell;
    private static String currentScreen = "s1";
    private static final PrintLabClient client = new PrintLabClient();

    // Riferimenti ai pulsanti di nav per aggiornare lo stile attivo/non attivo
    private static Button btnNavS1;
    private static Button btnNavS2;
    private static Button btnNavS3;

    // Label del sottotitolo nella top bar (aggiornata al cambio schermata)
    private static Label lblSottotitolo;

    // Filamento da pre-selezionare in S2 quando si arriva da S3 ("Nuova stampa da bobina")
    private static Filamento filamentoDaPreselezionare;

    @Override
    public void start(Stage stage) throws IOException {
        // Attivazione tema globale scuro AtlantaFX PrimerDark prima di creare la Scene
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());

        shell = new BorderPane();

        // --- Top bar fissa: navbar sempre visibile, non si ricrea al cambio schermata ---
        shell.setTop(creaTopBar());

        // --- Contenuto centrale: si sostituisce a ogni navigazione ---
        setContent("s1");

        scene = new Scene(shell, 1180, 720);
        scene.getStylesheets().add(
                App.class.getResource("/com/printlab/app/styles.css").toExternalForm());

        stage.setTitle("PrintLab — Gestione Filamenti e Stampe 3D");
        stage.setScene(scene);
        stage.setMinWidth(960);
        stage.setMinHeight(600);
        stage.show();
    }

    /**
     * Crea la top bar fissa con titolo a sinistra, navbar al centro e pulsanti
     * azione a destra. La navbar non viene mai distrutta: resta ancorata al
     * centro della barra superiore indipendentemente dalla schermata attiva.
     */
    private static HBox creaTopBar() {
        HBox topBar = new HBox(16.0);
        topBar.getStyleClass().add("top-bar");
        topBar.setPadding(new Insets(12.0, 20.0, 12.0, 20.0));

        // Titolo a sinistra
        VBox titoloBox = new VBox(4.0);
        Label appName = new Label("PrintLab");
        appName.setFont(new Font(18.0));
        lblSottotitolo = new Label(titoloSchermata(currentScreen));
        lblSottotitolo.setFont(new Font(12.0));
        titoloBox.getChildren().addAll(appName, lblSottotitolo);

        // Spazio elastico a sinistra
        Region spacerSinistro = new Region();
        HBox.setHgrow(spacerSinistro, Priority.ALWAYS);

        // Navbar al centro (pulsanti a larghezza fissa per stabilità di posizione)
        HBox navbar = new HBox(8.0);
        navbar.getStyleClass().add("navbar");

        btnNavS1 = creaPulsanteNav("Panoramica", "s1", true);
        btnNavS2 = creaPulsanteNav("Stampe", "s2", false);
        btnNavS3 = creaPulsanteNav("Bobine", "s3", false);

        navbar.getChildren().addAll(btnNavS1, btnNavS2, btnNavS3);

        // Spazio elastico a destra
        Region spacerDestro = new Region();
        HBox.setHgrow(spacerDestro, Priority.ALWAYS);

        // Pulsante Inizializza DB a destra (sempre disponibile)
        Button btnInizializzaDb = new Button("Inizializza DB");
        btnInizializzaDb.getStyleClass().add("button-outlined");
        btnInizializzaDb.setOnAction(e -> handleInizializzaDb());

        topBar.getChildren().addAll(titoloBox, spacerSinistro, navbar, spacerDestro, btnInizializzaDb);
        return topBar;
    }

    private static Button creaPulsanteNav(String testo, String schermata, boolean attivo) {
        Button btn = new Button(testo);
        btn.setMinWidth(120.0);
        btn.getStyleClass().add(attivo ? "accent" : "button-outlined");
        btn.setOnAction(e -> {
            try {
                setContent(schermata);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });
        return btn;
    }

    /**
     * Aggiorna gli stili dei pulsanti di nav e il sottotitolo in base alla schermata attiva.
     */
    private static void setAttivo(String schermataAttiva) {
        currentScreen = schermataAttiva;

        if ("s1".equals(schermataAttiva)) {
            lblSottotitolo.setText("Gestione Filamenti e Stampe 3D");
        } else if ("s2".equals(schermataAttiva)) {
            lblSottotitolo.setText("Aggiungi Stampa / Visualizza Stampe");
        } else if ("s3".equals(schermataAttiva)) {
            lblSottotitolo.setText("Dettaglio Bobine con Filtri");
        } else {
            lblSottotitolo.setText("");
        }

        btnNavS1.getStyleClass().removeAll("accent", "button-outlined");
        btnNavS2.getStyleClass().removeAll("accent", "button-outlined");
        btnNavS3.getStyleClass().removeAll("accent", "button-outlined");
        btnNavS1.getStyleClass().add("s1".equals(schermataAttiva) ? "accent" : "button-outlined");
        btnNavS2.getStyleClass().add("s2".equals(schermataAttiva) ? "accent" : "button-outlined");
        btnNavS3.getStyleClass().add("s3".equals(schermataAttiva) ? "accent" : "button-outlined");
    }

    private static String titoloSchermata(String schermata) {
        if ("s1".equals(schermata)) {
            return "Gestione Filamenti e Stampe 3D";
        } else if ("s2".equals(schermata)) {
            return "Aggiungi Stampa / Visualizza Stampe";
        } else if ("s3".equals(schermata)) {
            return "Dettaglio Bobine con Filtri";
        }
        return "";
    }

    /**
     * Cambia il contenuto centrale della shell caricando il FXML indicato.
     * La navbar nella top rimane sempre la stessa istanza (non si sposta).
     *
     * @param fxml nome del file FXML senza estensione (es. "s1", "s2", "s3")
     * @throws IOException se il file FXML non può essere caricato
     */
    static void setContent(String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        Parent content = loader.load();
        shell.setCenter(content);
        setAttivo(fxml);
    }

    /**
     * Cambia il contenuto centrale e restituisce il controller caricato, per
     * permettere l'iniezione di dipendenze tra schermate (es. pre-selezione bobina).
     *
     * @param fxml nome del file FXML senza estensione (es. "s1", "s2", "s3")
     * @param <T>  tipo del controller
     * @return il controller della view caricata
     * @throws IOException se il file FXML non può essere caricato
     */
    static <T> T setContentAndGetController(String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        Parent content = loader.load();
        shell.setCenter(content);
        setAttivo(fxml);
        return loader.getController();
    }

    /**
     * Restituisce il filamento da pre-selezionare in S2 (impostato da S3 prima
     * di navigare) e lo consuma (viene restituito una sola volta).
     */
    static Filamento prelevaFilamentoPreselezionato() {
        Filamento f = filamentoDaPreselezionare;
        filamentoDaPreselezionare = null;
        return f;
    }

    /**
     * Imposta il filamento da pre-selezionare nella schermata S2 al prossimo caricamento.
     */
    static void impostaFilamentoPreselezionato(Filamento filamento) {
        filamentoDaPreselezionare = filamento;
    }

    /**
     * Gestisce il pulsante "Inizializza DB" (RF‑15, Scenario 3.4).
     * Invoca l'inizializzazione MANUALE (reset completo) tramite POST /inizializza
     e ricarica la schermata corrente.
     */
    private static void handleInizializzaDb() {
        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<Map<String, Integer>>() {
            @Override
            public Map<String, Integer> call() throws Exception {
                return client.inizializzaDb();
            }
        }, new java.util.function.Consumer<Map<String, Integer>>() {
            @Override
            public void accept(Map<String, Integer> result) {
                try {
                    Integer bobine = result != null ? result.get("bobine") : 0;
                    Integer stampe = result != null ? result.get("stampe") : 0;
                    Alert alert = new Alert(AlertType.INFORMATION);
                    alert.setTitle("Inizializzazione DB");
                    alert.setHeaderText(null);
                    alert.setContentText("Database inizializzato con successo con " + bobine
                            + " bobine e " + stampe + " stampe di esempio");
                    alert.showAndWait();
                    // Ricarica la schermata corrente per riflettere i nuovi dati
                    setContent(currentScreen);
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                Alert alert = new Alert(AlertType.ERROR);
                alert.setTitle("Errore inizializzazione DB");
                alert.setHeaderText(null);
                alert.setContentText("Non e' possibile inizializzare il database: " + errore);
                alert.showAndWait();
            }
        });
    }

    public static void main(String[] args) {
        launch();
    }
}
