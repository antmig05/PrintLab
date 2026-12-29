package com.printlab.app;

import com.printlab.app.model.Filamento;
import com.printlab.app.model.Stampa3D;
import com.printlab.app.model.StampaFilamentoDettaglio;
import com.printlab.app.model.enums.EsitoStampa;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.util.Callback;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller JavaFX della schermata {@code S2 – Aggiungi Stampa / Visualizza Stampe}.
 * <p>
 * Layout coerente con {@code docs/SPEC.md} (sezione 4):
 * <ul>
 *   <li><b>Card sinistra</b>: form per registrare una nuova stampa con campo nome,
 *       tabella bobine disponibili (checkbox + campo peso consumato per ciascuna),
 *       combo esito e pulsante "Salva Stampa".</li>
 *   <li><b>Card centro</b>: elenco di tutte le stampe registrate con tabella
 *       (nome, bobine usate, peso totale, esito, residuo bobine).</li>
 * </ul>
 * <p>
 * Il controller comunica con il backend tramite {@link PrintLabClient} e
 * {@link EsecutoreAsincrono} (pattern client-server REST puro).
 *
 * @see PrintLabClient
 * @see EsecutoreAsincrono
 */
public class S2Controller implements Initializable {

    // ------------------------------------------------------------------
    // Componenti UI (injected da FXML)
    // ------------------------------------------------------------------

    @FXML
    private TextField fieldNomeStampa;

    @FXML
    private TableView<BobinaRiga> tabellaBobineDisponibili;

    @FXML
    private ComboBox<EsitoStampa> comboEsito;

    @FXML
    private Label labelMessaggio;

    @FXML
    private TableView<StampaRiepilogoS2> tabellaStampe;

    @FXML
    private TableColumn<StampaRiepilogoS2, String> colNomeStampa;

    @FXML
    private TableColumn<StampaRiepilogoS2, String> colBobineUsate;

    @FXML
    private TableColumn<StampaRiepilogoS2, String> colPesoTotale;

    @FXML
    private TableColumn<StampaRiepilogoS2, String> colEsitoStampa;

    @FXML
    private TableColumn<StampaRiepilogoS2, String> colDataStampa;

    // ------------------------------------------------------------------
    // Pre-selezione filamento (impostata da S3 prima di navigare a S2)
    // ------------------------------------------------------------------

    private void applicaPreselezioneFilamento() {
        Filamento filamento = App.prelevaFilamentoPreselezionato();
        if (filamento != null) {
            selezionaFilamentoIniziale(filamento);
        }
    }

    // ------------------------------------------------------------------
    // Dipendenze
    // ------------------------------------------------------------------

    private final PrintLabClient client = new PrintLabClient();
    private final List<BobinaRiga> righeBobine = new ArrayList<>();

    // ------------------------------------------------------------------
    // Inizializzazione
    // ------------------------------------------------------------------

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        tabellaBobineDisponibili.setEditable(true);
        tabellaBobineDisponibili.getColumns().clear();

        // Colonna "Seleziona" con CheckBox
        TableColumn<BobinaRiga, Boolean> colSeleziona = new TableColumn<>("Seleziona");
        colSeleziona.setPrefWidth(80.0);
        colSeleziona.setEditable(true);
        colSeleziona.setCellValueFactory(cellData -> cellData.getValue().selezionatoProperty());
        colSeleziona.setCellFactory(CheckBoxTableCell.forTableColumn(colSeleziona));
        tabellaBobineDisponibili.getColumns().add(colSeleziona);

        // Colonna "Bobina"
        TableColumn<BobinaRiga, String> colBobina = new TableColumn<>("Bobina");
        colBobina.setPrefWidth(160.0);
        colBobina.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("descrizioneBobina"));
        tabellaBobineDisponibili.getColumns().add(colBobina);

        // Colonna "Peso Residuo (g)"
        TableColumn<BobinaRiga, String> colResiduo = new TableColumn<>("Peso Residuo (g)");
        colResiduo.setPrefWidth(120.0);
        colResiduo.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("pesoResiduoTexto"));
        tabellaBobineDisponibili.getColumns().add(colResiduo);

        // Colonna "Peso Consumato (g)" con TextField editabile
        TableColumn<BobinaRiga, String> colPesoConsumato = new TableColumn<>("Peso Consumato (g)");
        colPesoConsumato.setPrefWidth(130.0);
        colPesoConsumato.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("pesoConsumatoTexto"));
        colPesoConsumato.setCellFactory(new Callback<TableColumn<BobinaRiga, String>, TableCell<BobinaRiga, String>>() {
            @Override
            public TableCell<BobinaRiga, String> call(TableColumn<BobinaRiga, String> param) {
                return new TableCell<BobinaRiga, String>() {
                    private final TextField textField = new TextField();

                    {
                        textField.setPrefWidth(110.0);
                        textField.textProperty().addListener((obs, oldVal, newVal) -> {
                            BobinaRiga riga = getItem() != null ? getTableView().getItems().get(getIndex()) : null;
                            if (riga != null && newVal != null && !newVal.isEmpty()) {
                                try {
                                    riga.setPesoConsumato(new BigDecimal(newVal));
                                } catch (NumberFormatException e) {
                                    // ignora input non numerico durante la digitazione
                                }
                            }
                        });
                    }

                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        textField.disableProperty().unbind();
                        if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                            setGraphic(null);
                            setText(null);
                        } else {
                            BobinaRiga riga = getTableView().getItems().get(getIndex());
                            textField.setText(riga.getPesoConsumatoTexto());
                            textField.disableProperty().bind(riga.selezionatoProperty().not());
                            setGraphic(textField);
                            setText(null);
                        }
                    }
                };
            }
        });
        tabellaBobineDisponibili.getColumns().add(colPesoConsumato);

        // Colonne tabella stampe
        colNomeStampa.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("nome"));
        colDataStampa.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("dataStampa"));
        colBobineUsate.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("bobineUsate"));
        colPesoTotale.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("pesoTotale"));
        colEsitoStampa.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("esito"));

        // Colonna esito come badge (senza switch expression)
        colEsitoStampa.setCellFactory(new Callback<TableColumn<StampaRiepilogoS2, String>, TableCell<StampaRiepilogoS2, String>>() {
            @Override
            public TableCell<StampaRiepilogoS2, String> call(TableColumn<StampaRiepilogoS2, String> param) {
                return new TableCell<StampaRiepilogoS2, String>() {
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

        // Popola combo esito con tutti i valori di EsitoStampa
        comboEsito.setItems(FXCollections.observableArrayList(List.of(EsitoStampa.values())));
        comboEsito.getSelectionModel().selectFirst();

        // Aggiorna abilitazione campo peso quando cambia la selezione
        tabellaBobineDisponibili.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            aggiornaStatoCampi();
        });

        // Carica i dati dal backend appena si apre la schermata
        caricaDati();
    }

    private void aggiornaStatoCampi() {
        // Forza il refresh visivo delle celle per aggiornare l'abilitazione dei campi peso
        tabellaBobineDisponibili.refresh();
    }

    // ------------------------------------------------------------------
    // Caricamento dati
    // ------------------------------------------------------------------

    private void caricaDati() {
        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<List<Filamento>>() {
            @Override
            public List<Filamento> call() throws Exception {
                return client.getFilamenti();
            }
        }, new java.util.function.Consumer<List<Filamento>>() {
            @Override
            public void accept(List<Filamento> filamenti) {
                righeBobine.clear();
                for (Filamento f : filamenti) {
                    righeBobine.add(new BobinaRiga(f));
                }
                tabellaBobineDisponibili.setItems(FXCollections.observableArrayList(righeBobine));

                // Pre-seleziona il filamento se arrivato da S3 ("Nuova stampa da bobina")
                applicaPreselezioneFilamento();

                // Carica anche le stampe esistenti
                EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<List<Stampa3D>>() {
                    @Override
                    public List<Stampa3D> call() throws Exception {
                        return client.getStampe();
                    }
                }, new java.util.function.Consumer<List<Stampa3D>>() {
                    @Override
                    public void accept(List<Stampa3D> stampe) {
                        // Carica le bobine usate da ogni stampa (una sola richiesta)
                        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<Map<Long, List<StampaFilamentoDettaglio>>>() {
                            @Override
                            public Map<Long, List<StampaFilamentoDettaglio>> call() throws Exception {
                                return client.getFilamentiPerTutteLeStampe();
                            }
                        }, new java.util.function.Consumer<Map<Long, List<StampaFilamentoDettaglio>>>() {
                            @Override
                            public void accept(Map<Long, List<StampaFilamentoDettaglio>> filamentiPerStampa) {
                                javafx.collections.ObservableList<StampaRiepilogoS2> stampeRiepilogo = FXCollections.observableArrayList();
                                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                                for (Stampa3D s : stampe) {
                                    String bobineTexto = "-";
                                    List<StampaFilamentoDettaglio> bobine = filamentiPerStampa.get(s.getId());
                                    if (bobine != null && !bobine.isEmpty()) {
                                        StringBuilder sb = new StringBuilder();
                                        boolean primo = true;
                                        for (StampaFilamentoDettaglio b : bobine) {
                                            if (!primo) {
                                                sb.append(", ");
                                            }
                                            primo = false;
                                            sb.append(b.formattaRiepilogo());
                                        }
                                        bobineTexto = sb.toString();
                                    }
                                    String dataTexto = "-";
                                    if (s.getDataCreazione() != null) {
                                        dataTexto = fmt.format(s.getDataCreazione());
                                    }
                                    stampeRiepilogo.add(new StampaRiepilogoS2(
                                        s.getId(),
                                        s.getNome(),
                                        s.getEsito() != null ? s.getEsito().name() : "-",
                                        s.getConsumoTotaleFilamento() != null ? s.getConsumoTotaleFilamento().toString() : "0",
                                        bobineTexto,
                                        dataTexto
                                    ));
                                }
                                tabellaStampe.setItems(stampeRiepilogo);
                            }
                        }, new java.util.function.Consumer<String>() {
                            @Override
                            public void accept(String errore) {
                                labelMessaggio.setText("Errore caricamento bobine stampe: " + errore);
                            }
                        });
                    }
                }, new java.util.function.Consumer<String>() {
                    @Override
                    public void accept(String errore) {
                        labelMessaggio.setText("Errore caricamento stampe: " + errore);
                    }
                });
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                labelMessaggio.setText("Errore caricamento filamenti: " + errore);
            }
        });
    }

    // ------------------------------------------------------------------
    // Azioni UI
    // ------------------------------------------------------------------

    /**
     * Gestisce il pulsante "Salva Stampa".
     * Raccoglie nome, bobine selezionate con pesi, esito e invoca il backend.
     */
    @FXML
    private void handleSalvaStampa() {
        String nome = fieldNomeStampa.getText();
        if (nome == null || nome.isBlank()) {
            labelMessaggio.setText("Il nome della stampa è obbligatorio");
            return;
        }

        EsitoStampa esito = comboEsito.getValue();
        if (esito == null) {
            labelMessaggio.setText("Seleziona un esito");
            return;
        }

        // Raccogli consumi dalle righe selezionate con peso valido
        Map<Long, BigDecimal> consumiPerFilamento = new HashMap<>();
        boolean almenoUnaSelezione = false;

        for (BobinaRiga riga : righeBobine) {
            if (riga.isSelezionato() && riga.getPesoConsumato() != null
                    && riga.getPesoConsumato().compareTo(BigDecimal.ZERO) > 0) {
                consumiPerFilamento.put(riga.getFilamento().getId(), riga.getPesoConsumato());
                almenoUnaSelezione = true;
            }
        }

        if (!almenoUnaSelezione) {
            labelMessaggio.setText("Seleziona almeno una bobina con peso consumato > 0");
            return;
        }

        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<Stampa3D>() {
            @Override
            public Stampa3D call() throws Exception {
                return client.creaStampa(nome, esito, "", consumiPerFilamento);
            }
        }, new java.util.function.Consumer<Stampa3D>() {
            @Override
            public void accept(Stampa3D stampa) {
                labelMessaggio.setText("Stampa salvata con successo");
                fieldNomeStampa.clear();
                comboEsito.getSelectionModel().selectFirst();
                for (BobinaRiga riga : righeBobine) {
                    riga.setSelezionato(false);
                    riga.setPesoConsumato(BigDecimal.ZERO);
                }
                caricaDati(); // ricarica entrambe le tabelle
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                labelMessaggio.setText("Errore: " + errore);
            }
        });
    }

    /**
     * Pre-seleziona una bobina specifica nella tabella delle bobine disponibili
     * (chiamato da S3 quando si apre "Nuova Stampa da Bobina").
     *
     * @param filamento filamento da selezionare (non {@code null})
     */
    public void selezionaFilamentoIniziale(Filamento filamento) {
        if (filamento == null) {
            return;
        }
        for (BobinaRiga riga : righeBobine) {
            if (riga.getFilamento().getId().equals(filamento.getId())) {
                riga.setSelezionato(true);
                tabellaBobineDisponibili.getSelectionModel().select(riga);
                tabellaBobineDisponibili.scrollTo(riga);
                break;
            }
        }
    }

    // ------------------------------------------------------------------
    // Classe interna: riga di bobina nella tabella disponibili
    // ------------------------------------------------------------------

    public static class BobinaRiga {
        private final Filamento filamento;
        private final javafx.beans.property.BooleanProperty selezionato;
        private final javafx.beans.property.StringProperty pesoConsumatoTexto;

        public BobinaRiga(Filamento filamento) {
            this.filamento = filamento;
            this.selezionato = new javafx.beans.property.SimpleBooleanProperty(false);
            this.pesoConsumatoTexto = new javafx.beans.property.SimpleStringProperty("0");
        }

        public Filamento getFilamento() {
            return filamento;
        }

        public boolean isSelezionato() {
            return selezionato.get();
        }

        public javafx.beans.property.BooleanProperty selezionatoProperty() {
            return selezionato;
        }

        public void setSelezionato(boolean selezionato) {
            this.selezionato.set(selezionato);
            if (!selezionato) {
                setPesoConsumato(BigDecimal.ZERO);
            }
        }

        public String getDescrizioneBobina() {
            return filamento.getNome() + " — " + filamento.getMarca();
        }

        public String getPesoResiduoTexto() {
            return (filamento.getPesoResiduo() != null ? filamento.getPesoResiduo().toString() : "0");
        }

        public String getPesoConsumatoTexto() {
            return pesoConsumatoTexto.get();
        }

        public void setPesoConsumato(BigDecimal peso) {
            if (peso == null) {
                peso = BigDecimal.ZERO;
            }
            this.pesoConsumatoTexto.set(peso.toString());
        }

        public BigDecimal getPesoConsumato() {
            try {
                String testo = pesoConsumatoTexto.get();
                if (testo == null || testo.isBlank()) {
                    return BigDecimal.ZERO;
                }
                return new BigDecimal(testo);
            } catch (NumberFormatException e) {
                return BigDecimal.ZERO;
            }
        }
    }

    // ------------------------------------------------------------------
    // Classe interna: riga di stampa nella tabella storico
    // ------------------------------------------------------------------

    public static class StampaRiepilogoS2 {
        private final Long id;
        private final String nome;
        private final String bobineUsate;
        private final String pesoTotale;
        private final String esito;
        private final String dataStampa;

        public StampaRiepilogoS2(Long id, String nome, String esito, String pesoTotale,
                                 String bobineUsate, String dataStampa) {
            this.id = id;
            this.nome = nome;
            this.esito = esito;
            this.pesoTotale = pesoTotale;
            this.bobineUsate = bobineUsate;
            this.dataStampa = dataStampa;
        }

        public Long getId() {
            return id;
        }

        public String getNome() {
            return nome;
        }

        public String getBobineUsate() {
            return bobineUsate;
        }

        public String getPesoTotale() {
            return pesoTotale;
        }

        public String getEsito() {
            return esito;
        }

        public String getDataStampa() {
            return dataStampa;
        }
    }
}
