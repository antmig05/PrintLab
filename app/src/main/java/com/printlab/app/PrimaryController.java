package com.printlab.app;

import com.printlab.facade.PrintLabFacade;
import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.enums.ProblemaComune;
import com.printlab.ui.controller.CtrlS1_Panoramica;
import com.printlab.ui.controller.StatoIndicatore;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Callback;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller JavaFX della schermata {@code S1 – Panoramica Generale}.
 * <p>
 * Layout coerente con {@code docs/SPEC.md} (sezione 4):
 * <ul>
 *   <li><b>Pannello sinistro</b>: titolo e sintesi, elenco bobine (ListView con indicatori colorati),
 *       controlli ("Inizializza DB", "Nuova Stampa").</li>
 *   <li><b>Centro</b>: storico stampe 3D (TableView con nome, materiale, esito, peso totale).</li>
 *   <li><b>Destra</b>: colonna {@code Diagnosi AI} con menu a tendina "Problema comune" (RF‑14),
 *       pulsante "Genera diagnosi", area output JSON e messaggio di stato.</li>
 * </ul>
 * <p>
 * Il controller delega l'accesso ai dati a {@link PrintLabFacade} e usa
 * {@link CtrlS1_Panoramica} per gli indicatori visivi (Observer pattern, RB‑4).
 * La diagnosi LLM viene richiesta tramite chiamata HTTP a {@code POST /api/diagnosis}.
 *
 * @see PrintLabFacade
 * @see CtrlS1_Panoramica
 * @see StatoIndicatore
 */
public class PrimaryController implements Initializable {

    // ------------------------------------------------------------------
    // Componenti UI (injected da FXML)
    // ------------------------------------------------------------------

    @FXML
    private ListView<Filamento> listFilamenti;

    @FXML
    private TableView<StampaRiepilogo> tabellaStampe;

    @FXML
    private TableColumn<StampaRiepilogo, String> colNome;

    @FXML
    private TableColumn<StampaRiepilogo, String> colEsito;

    @FXML
    private TableColumn<StampaRiepilogo, String> colPesoTotale;

    @FXML
    private ComboBox<ProblemaComune> comboProblemaComune;

    @FXML
    private Button btnGeneraDiagnosi;

    @FXML
    private TextArea areaDiagnosi;

    @FXML
    private Label labelStatoDiagnosi;

    @FXML
    private Button btnInizializzaDb;

    @FXML
    private Button btnNuovaStampa;

    // ------------------------------------------------------------------
    // Dipendenze
    // ------------------------------------------------------------------

    private PrintLabFacade facade;
    private final CtrlS1_Panoramica ctrlS1 = new CtrlS1_Panoramica();
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private StampaRiepilogo stampaSelezionata;

    /**
     * Imposta il facade backend. Può essere invocato da {@link App} dopo aver
     * inizializzato il contesto Spring. Se {@code null}, la schermata mostra
     * dati placeholder e le operazioni di scrittura sono disabilitate.
     *
     * @param facade facade backend (può essere {@code null} in assenza di Spring context)
     */
    public void setFacade(PrintLabFacade facade) {
        this.facade = facade;
        btnInizializzaDb.setDisable(facade == null);
        btnNuovaStampa.setDisable(facade == null);
        btnGeneraDiagnosi.setDisable(facade == null);
        if (facade != null) {
            caricaDati();
        }
    }

    // ------------------------------------------------------------------
    // Inizializzazione
    // ------------------------------------------------------------------

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Configura colonne tabella stampe
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colEsito.setCellValueFactory(new PropertyValueFactory<>("esito"));
        colPesoTotale.setCellValueFactory(new PropertyValueFactory<>("pesoTotale"));

        // Configura ListView filamenti con indicatore colorato
        listFilamenti.setCellFactory(new Callback<ListView<Filamento>, ListCell<Filamento>>() {
            @Override
            public ListCell<Filamento> call(ListView<Filamento> param) {
                return new ListCell<Filamento>() {
                    private final Circle indicatore = new Circle(6.0);
                    private final HBox contenuto = new HBox(8.0, indicatore, new Label());

                    {
                        contenuto.setStyle("-fx-padding: 4 8 4 8;");
                    }

                    @Override
                    protected void updateItem(Filamento item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setGraphic(null);
                            setText(null);
                        } else {
                            ((Label) contenuto.getChildren().get(1)).setText(
                                item.getNome() + " — " + item.getMarca() + " — residuo " +
                                item.getPesoResiduo() + "g"
                            );
                            StatoIndicatore stato = ctrlS1.getStato(item.getId());
                            Color colore;
                            if (stato == StatoIndicatore.ROSSO) {
                                colore = Color.RED;
                            } else if (stato == StatoIndicatore.GIALLO) {
                                colore = Color.ORANGE;
                            } else {
                                colore = Color.GREEN;
                            }
                            indicatore.setFill(colore);
                            setGraphic(contenuto);
                            setText(null);
                        }
                    }
                };
            }
        });

        // Selezione stampa nella tabella
        tabellaStampe.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            stampaSelezionata = newVal;
            btnGeneraDiagnosi.setDisable(newVal == null || facade == null);
        });

        // Popola ComboBox Problema Comune (RF‑14)
        comboProblemaComune.setItems(FXCollections.observableList(List.of(ProblemaComune.values())));
        comboProblemaComune.getSelectionModel().selectFirst();

        // Se il facade è già impostato, carica i dati
        if (facade != null) {
            caricaDati();
        }
    }

    // ------------------------------------------------------------------
    // Caricamento dati
    // ------------------------------------------------------------------

    private void caricaDati() {
        if (facade == null) {
            return;
        }

        // Filamenti
        List<Filamento> filamenti = facade.caricaFilamenti();
        ObservableList<Filamento> items = FXCollections.observableArrayList(filamenti);
        listFilamenti.setItems(items);

        // Aggiorna indicatori S1
        for (Filamento f : filamenti) {
            ctrlS1.aggiornaFilamento(f);
        }

        // Stampe
        List<Stampa3D> stampe = facade.trovaTuttiStampe();
        ObservableList<StampaRiepilogo> stampeRiepilogo = FXCollections.observableArrayList();
        for (Stampa3D s : stampe) {
            stampeRiepilogo.add(new StampaRiepilogo(
                s.getId(),
                s.getNome(),
                s.getEsito() != null ? s.getEsito().name() : "-",
                s.getConsumoTotaleFilamento() != null ? s.getConsumoTotaleFilamento().toString() : "0"
            ));
        }
        tabellaStampe.setItems(stampeRiepilogo);
    }

    // ------------------------------------------------------------------
    // Azioni UI
    // ------------------------------------------------------------------

    /**
     * Gestisce il pulsante "Inizializza DB" (RF‑15, Scenario 3.4).
     * Invoca l'inizializzazione MANUALE (reset completo) tramite POST /inizializza.
     */
    @FXML
    private void handleInizializzaDb() {
        if (facade == null) {
            return;
        }
        try {
            Map<String, Integer> result = facade.inizializzaDatabaseManuale();
            areaDiagnosi.appendText("[Inizializza DB] Completato: " +
                result.get("bobine") + " bobine, " + result.get("stampe") + " stampe.\n");
            labelStatoDiagnosi.setText("Database inizializzato");
            caricaDati(); // ricarica i dati dopo il reset
        } catch (Exception e) {
            labelStatoDiagnosi.setText("Errore inizializzazione: " + e.getMessage());
            areaDiagnosi.appendText("[Inizializza DB] Errore: " + e.getMessage() + "\n");
        }
    }

    /**
     * Gestisce il pulsante "Nuova Stampa" e apre la schermata S2.
     */
    @FXML
    private void handleNuovaStampa() throws IOException {
        App.setRoot("secondary");
    }

    /**
     * Gestisce il pulsante "Genera diagnosi" (RF‑5, RF‑6, RF‑14).
     * Chiama POST /api/diagnosis con id_stampa e problema_comune selezionato.
     */
    @FXML
    private void handleGeneraDiagnosi() {
        if (stampaSelezionata == null || facade == null) {
            labelStatoDiagnosi.setText("Seleziona una stampa");
            return;
        }

        ProblemaComune problema = comboProblemaComune.getValue();
        if (problema == null) {
            labelStatoDiagnosi.setText("Seleziona un problema");
            return;
        }

        labelStatoDiagnosi.setText("Generando diagnosi...");
        areaDiagnosi.clear();

        // Costruisce JSON richiesta: {"id_stampa": N, "problema_comune": "Warping"}
        String jsonBody = "{\"id_stampa\": " + stampaSelezionata.id +
            ", \"problema_comune\": \"" + problema.name() + "\"}";

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:8080/api/diagnosis"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .timeout(java.time.Duration.ofSeconds(30))
            .build();

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenApply(HttpResponse::body)
            .thenAcceptAsync(responseBody -> {
                Platform.runLater(() -> {
                    areaDiagnosi.setText(responseBody);
                    labelStatoDiagnosi.setText("Diagnosi ricevuta");
                });
            })
            .exceptionallyAsync(ex -> {
                Platform.runLater(() -> {
                    String errore = "Impossibile contattare il servizio di diagnosi, riprova più tardi.";
                    areaDiagnosi.setText(errore);
                    labelStatoDiagnosi.setText("Errore API");
                });
                return null;
            });
    }

    // ------------------------------------------------------------------
    // DTO interno per le righe della tabella stampe
    // ------------------------------------------------------------------

    public static class StampaRiepilogo {
        private final Long id;
        private final String nome;
        private final String esito;
        private final String pesoTotale;

        public StampaRiepilogo(Long id, String nome, String esito, String pesoTotale) {
            this.id = id;
            this.nome = nome;
            this.esito = esito;
            this.pesoTotale = pesoTotale;
        }

        public Long getId() {
            return id;
        }

        public String getNome() {
            return nome;
        }

        public String getEsito() {
            return esito;
        }

        public String getPesoTotale() {
            return pesoTotale;
        }
    }
}
