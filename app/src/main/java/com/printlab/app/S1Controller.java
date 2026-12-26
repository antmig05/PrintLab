package com.printlab.app;

import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.enums.ProblemaComune;
import com.printlab.ui.controller.CtrlS1_Panoramica;
import com.printlab.ui.controller.StatoIndicatore;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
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
 *   <li><b>Top Bar</b>: titolo "PrintLab", sottotitolo, navbar di navigazione,
 *       pulsanti "Inizializza DB" e "Nuova Stampa".</li>
 *   <li><b>Card sinistra</b>: elenco bobine (ListView) con pallino colorato per
 *       stato indicatore, nome in grassetto, marca/materiale secondario,
 *       progress bar sottile per residuo filamento e testo "Xg / Yg".</li>
 *   <li><b>Card centro</b>: storico stampe 3D (TableView) con colonna esito
 *       resa come badge/pill arrotondata.</li>
 *   <li><b>Card destra</b>: colonna Diagnosi AI con menu a tendina
 *       "Problema comune" (RF‑14), pulsante "Genera diagnosi", area output
 *       JSON monospace e messaggio di stato.</li>
 * </ul>
 * <p>
 * Il controller comunica con il backend tramite {@link PrintLabClient} e
 * {@link EsecutoreAsincrono} (pattern client-server REST puro).
 *
 * @see PrintLabClient
 * @see EsecutoreAsincrono
 * @see CtrlS1_Panoramica
 * @see StatoIndicatore
 */
public class S1Controller implements Initializable {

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
    private Button btnNavS1;

    @FXML
    private Button btnNavS2;

    @FXML
    private Button btnNavS3;

    @FXML
    private Button btnInizializzaDb;

    @FXML
    private Button btnNuovaStampa;

    // ------------------------------------------------------------------
    // Dipendenze
    // ------------------------------------------------------------------

    private final PrintLabClient client = new PrintLabClient();
    private final CtrlS1_Panoramica ctrlS1 = new CtrlS1_Panoramica();
    private StampaRiepilogo stampaSelezionata;

    // ------------------------------------------------------------------
    // Inizializzazione
    // ------------------------------------------------------------------

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Configura colonne tabella stampe
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colEsito.setCellValueFactory(new PropertyValueFactory<>("esito"));
        colPesoTotale.setCellValueFactory(new PropertyValueFactory<>("pesoTotale"));

        // Colonna esito come badge/pill arrotondato
        colEsito.setCellFactory(new Callback<TableColumn<StampaRiepilogo, String>, TableCell<StampaRiepilogo, String>>() {
            @Override
            public TableCell<StampaRiepilogo, String> call(TableColumn<StampaRiepilogo, String> param) {
                return new TableCell<StampaRiepilogo, String>() {
                    private final Label badge = new Label();

                    {
                        badge.getStyleClass().add("esito-badge");
                    }

                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setGraphic(null);
                            setText(null);
                        } else {
                            badge.setText(item);
                            badge.getStyleClass().removeAll("badge-success", "badge-danger", "badge-warning");
                            if ("SUCCESSO".equals(item)) {
                                badge.getStyleClass().add("badge-success");
                            } else if ("FALLIMENTO".equals(item)) {
                                badge.getStyleClass().add("badge-danger");
                            } else {
                                badge.getStyleClass().add("badge-warning");
                            }
                            setGraphic(badge);
                            setText(null);
                        }
                    }
                };
            }
        });

        // Configura ListView filamenti con indicatore colorato e progress bar residuo
        listFilamenti.setCellFactory(new Callback<ListView<Filamento>, ListCell<Filamento>>() {
            @Override
            public ListCell<Filamento> call(ListView<Filamento> param) {
                return new ListCell<Filamento>() {
                    private final Circle indicatore = new Circle(6.0);
                    private final Label nomeLabel = new Label();
                    private final Label secondarioLabel = new Label();
                    private final ProgressBar progressBar = new ProgressBar();
                    private final Label pesoLabel = new Label();
                    private final VBox infoBox = new VBox(2.0, nomeLabel, secondarioLabel);
                    private final HBox progressRow = new HBox(6.0, progressBar, pesoLabel);
                    private final HBox contenuto = new HBox(10.0, indicatore, infoBox);
                    private final VBox root = new VBox(6.0, contenuto, progressRow);

                    {
                        progressBar.setPrefWidth(200.0);
                        progressBar.setPrefHeight(6.0);
                        pesoLabel.setStyle("-fx-text-fill: #8b949e; -fx-font-size: 11px;");
                        secondarioLabel.setStyle("-fx-text-fill: #8b949e; -fx-font-size: 11px;");
                        nomeLabel.setStyle("-fx-font-weight: bold;");
                        root.setStyle("-fx-padding: 6 8 6 8;");
                    }

                    @Override
                    protected void updateItem(Filamento item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setGraphic(null);
                            setText(null);
                        } else {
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

                            nomeLabel.setText(item.getNome());
                            secondarioLabel.setText(item.getMarca() + " · " + (item.getMateriale() != null ? item.getMateriale().name() : "-"));

                            BigDecimal pesoOriginale = item.getPesoOriginale();
                            BigDecimal pesoResiduo = item.getPesoResiduo();
                            double progresso = 0.0;
                            if (pesoOriginale != null && pesoOriginale.compareTo(BigDecimal.ZERO) > 0) {
                                progresso = pesoResiduo.doubleValue() / pesoOriginale.doubleValue();
                            }
                            progressBar.setProgress(progresso);
                            progressBar.getStyleClass().removeAll("progress-ro", "progress-gy", "progress-ve");
                            if (stato == StatoIndicatore.ROSSO) {
                                progressBar.getStyleClass().add("progress-ro");
                            } else if (stato == StatoIndicatore.GIALLO) {
                                progressBar.getStyleClass().add("progress-gy");
                            } else {
                                progressBar.getStyleClass().add("progress-ve");
                            }

                            String pesoTexto = (pesoResiduo != null ? pesoResiduo.toString() : "0")
                                    + "g / " + (pesoOriginale != null ? pesoOriginale.toString() : "0") + "g";
                            pesoLabel.setText(pesoTexto);

                            setGraphic(root);
                            setText(null);
                        }
                    }
                };
            }
        });

        // Selezione stampa nella tabella
        tabellaStampe.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            stampaSelezionata = newVal;
            btnGeneraDiagnosi.setDisable(newVal == null);
        });

        // Popola ComboBox Problema Comune (RF‑14)
        comboProblemaComune.setItems(FXCollections.observableList(List.of(ProblemaComune.values())));
        comboProblemaComune.getSelectionModel().selectFirst();

        // Carica i dati dal backend appena si apre la schermata
        caricaDati();
    }

    // ------------------------------------------------------------------
    // Caricamento dati
    // ------------------------------------------------------------------

    public void caricaDati() {
        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<List<Filamento>>() {
            @Override
            public List<Filamento> call() throws Exception {
                return client.getFilamenti();
            }
        }, new java.util.function.Consumer<List<Filamento>>() {
            @Override
            public void accept(List<Filamento> filamenti) {
                listFilamenti.setItems(FXCollections.observableArrayList(filamenti));

                // Aggiorna indicatori S1
                for (Filamento f : filamenti) {
                    ctrlS1.aggiornaFilamento(f);
                }

                // Carica anche le stampe
                EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<List<Stampa3D>>() {
                    @Override
                    public List<Stampa3D> call() throws Exception {
                        return client.getStampe();
                    }
                }, new java.util.function.Consumer<List<Stampa3D>>() {
                    @Override
                    public void accept(List<Stampa3D> stampe) {
                        javafx.collections.ObservableList<StampaRiepilogo> stampeRiepilogo = FXCollections.observableArrayList();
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
                }, new java.util.function.Consumer<String>() {
                    @Override
                    public void accept(String errore) {
                        labelStatoDiagnosi.setText("Errore caricamento stampe: " + errore);
                    }
                });
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                labelStatoDiagnosi.setText("Errore caricamento filamenti: " + errore);
            }
        });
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
        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<Map<String, Integer>>() {
            @Override
            public Map<String, Integer> call() throws Exception {
                return client.inizializzaDb();
            }
        }, new java.util.function.Consumer<Map<String, Integer>>() {
            @Override
            public void accept(Map<String, Integer> result) {
                areaDiagnosi.appendText("[Inizializza DB] Completato: " +
                    result.get("bobine") + " bobine, " + result.get("stampe") + " stampe.\n");
                labelStatoDiagnosi.setText("Database inizializzato");
                caricaDati(); // ricarica i dati dopo il reset
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                labelStatoDiagnosi.setText("Errore inizializzazione: " + errore);
                areaDiagnosi.appendText("[Inizializza DB] Errore: " + errore + "\n");
            }
        });
    }

    /**
     * Apre la schermata S2 – Aggiungi Stampa / Visualizza Stampe.
     */
    @FXML
    private void handleNuovaStampa() throws IOException {
        App.setRoot("s2");
    }

    /**
     * Naviga alla schermata S2 – Aggiungi Stampa / Visualizza Stampe.
     */
    @FXML
    private void handleNavS2() throws IOException {
        App.setRoot("s2");
    }

    /**
     * Naviga alla schermata S3 – Dettaglio Bobine con Filtri.
     */
    @FXML
    private void handleNavS3() throws IOException {
        App.setRoot("s3");
    }

    /**
     * Gestisce il pulsante "Genera diagnosi" (RF‑5, RF‑6, RF‑14).
     * Chiama POST /api/diagnosis con id_stampa e problema_comune selezionato.
     */
    @FXML
    private void handleGeneraDiagnosi() {
        if (stampaSelezionata == null) {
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

        final long idStampa = stampaSelezionata.getId();
        final ProblemaComune problemaFinale = problema;

        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<String>() {
            @Override
            public String call() throws Exception {
                return client.generaDiagnosi(idStampa, problemaFinale);
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String responseBody) {
                Platform.runLater(new java.lang.Runnable() {
                    @Override
                    public void run() {
                        areaDiagnosi.setText(responseBody);
                        labelStatoDiagnosi.setText("Diagnosi ricevuta");
                    }
                });
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                Platform.runLater(new java.lang.Runnable() {
                    @Override
                    public void run() {
                        String messaggio = "Impossibile contattare il servizio di diagnosi, riprova più tardi.";
                        if (errore != null && !errore.isEmpty()) {
                            messaggio = errore;
                        }
                        areaDiagnosi.setText(messaggio);
                        labelStatoDiagnosi.setText("Errore API");
                    }
                });
            }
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
