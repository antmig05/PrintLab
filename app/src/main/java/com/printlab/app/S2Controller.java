package com.printlab.app;

import com.printlab.facade.PrintLabFacade;
import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.enums.EsitoStampa;
import com.printlab.validation.context.ValidationContext;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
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
 * Il controller delega l'accesso ai dati a {@link PrintLabFacade} e gestisce la
 * validazione delle regole di business (RB-1, RB-2, RB-3) tramite
 * {@link PrintLabFacade#salvaStampa(Stampa3D, java.util.List)}.
 *
 * @see PrintLabFacade
 * @see ValidationContext.FilamentoConsumo
 */
public class S2Controller implements Initializable {

    // ------------------------------------------------------------------
    // Componenti UI (injected da FXML)
    // ------------------------------------------------------------------

    @FXML
    private Button btnNavS1;

    @FXML
    private Button btnNavS2;

    @FXML
    private Button btnNavS3;

    @FXML
    private TextField fieldNomeStampa;

    @FXML
    private TableView<BobinaRiga> tabellaBobineDisponibili;

    @FXML
    private ComboBox<EsitoStampa> comboEsito;

    @FXML
    private Button btnSalvaStampa;

    @FXML
    private Label labelMessaggio;

    @FXML
    private Button btnTornaS1;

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
    private TableColumn<StampaRiepilogoS2, String> colResiduoBobine;

    // ------------------------------------------------------------------
    // Dipendenze
    // ------------------------------------------------------------------

    private PrintLabFacade facade;
    private final List<BobinaRiga> righeBobine = new ArrayList<>();

    /**
     * Imposta il facade backend.
     *
     * @param facade facade backend (può essere {@code null} in assenza di Spring context)
     */
    public void setFacade(PrintLabFacade facade) {
        this.facade = facade;
        btnSalvaStampa.setDisable(facade == null);
        btnTornaS1.setDisable(facade == null);
        if (facade != null) {
            caricaDati();
        }
    }

    // ------------------------------------------------------------------
    // Inizializzazione
    // ------------------------------------------------------------------

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Colonna "Seleziona" con CheckBox
        TableColumn<BobinaRiga, Boolean> colSeleziona = new TableColumn<>("Seleziona");
        colSeleziona.setPrefWidth(80.0);
        colSeleziona.setCellValueFactory(cellData -> cellData.getValue().selezionatoProperty());
        colSeleziona.setCellFactory(new Callback<TableColumn<BobinaRiga, Boolean>, TableCell<BobinaRiga, Boolean>>() {
            @Override
            public TableCell<BobinaRiga, Boolean> call(TableColumn<BobinaRiga, Boolean> param) {
                return new CheckBoxTableCell<>();
            }
        });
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
                        if (empty || getItem() == null) {
                            setGraphic(null);
                            setText(null);
                        } else {
                            BobinaRiga riga = getTableView().getItems().get(getIndex());
                            textField.setText(riga.getPesoConsumatoTexto());
                            textField.setDisable(!riga.isSelezionato());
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
        colBobineUsate.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("bobineUsate"));
        colPesoTotale.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("pesoTotale"));
        colEsitoStampa.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("esito"));
        colResiduoBobine.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("residuoBobine"));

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

        // Se il facade è già impostato, carica i dati
        if (facade != null) {
            caricaDati();
        }
    }

    private void aggiornaStatoCampi() {
        // Abilita/disabilita i campi peso in base alla selezione delle righe
        for (BobinaRiga riga : righeBobine) {
            // Il TableView gestisce già la disabilitazione nella cell factory,
            // ma forziamo il refresh visivo se necessario.
        }
    }

    // ------------------------------------------------------------------
    // Caricamento dati
    // ------------------------------------------------------------------

    private void caricaDati() {
        if (facade == null) {
            return;
        }

        // Carica filamenti disponibili nella tabella a sinistra
        List<Filamento> filamenti = facade.caricaFilamenti();
        righeBobine.clear();
        for (Filamento f : filamenti) {
            righeBobine.add(new BobinaRiga(f));
        }
        tabellaBobineDisponibili.setItems(FXCollections.observableArrayList(righeBobine));

        // Carica stampe esistenti nella tabella al centro
        List<Stampa3D> stampe = facade.trovaTuttiStampe();
        javafx.collections.ObservableList<StampaRiepilogoS2> stampeRiepilogo = FXCollections.observableArrayList();
        for (Stampa3D s : stampe) {
            stampeRiepilogo.add(new StampaRiepilogoS2(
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
     * Gestisce il pulsante "Salva Stampa".
     * Raccoglie nome, bobine selezionate con pesi, esito e invoca il backend.
     */
    @FXML
    private void handleSalvaStampa() {
        if (facade == null) {
            return;
        }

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
        List<ValidationContext.FilamentoConsumo> consumi = new ArrayList<>();
        BigDecimal pesoTotale = BigDecimal.ZERO;
        boolean almenoUnaSelezione = false;

        for (BobinaRiga riga : righeBobine) {
            if (riga.isSelezionato() && riga.getPesoConsumato() != null
                    && riga.getPesoConsumato().compareTo(BigDecimal.ZERO) > 0) {
                consumi.add(new ValidationContext.FilamentoConsumo(riga.getFilamento().getId(), riga.getPesoConsumato()));
                pesoTotale = pesoTotale.add(riga.getPesoConsumato());
                almenoUnaSelezione = true;
            }
        }

        if (!almenoUnaSelezione) {
            labelMessaggio.setText("Seleziona almeno una bobina con peso consumato > 0");
            return;
        }

        // Costruisce la stampa (id=null = nuova creazione)
        Stampa3D stampa = new Stampa3D(
            null,
            nome,
            esito,
            "",
            LocalDateTime.now(),
            null,
            null,
            pesoTotale
        );

        try {
            facade.salvaStampa(stampa, consumi);
            labelMessaggio.setText("Stampa salvata con successo");
            fieldNomeStampa.clear();
            comboEsito.getSelectionModel().selectFirst();
            for (BobinaRiga riga : righeBobine) {
                riga.setSelezionato(false);
                riga.setPesoConsumato(BigDecimal.ZERO);
            }
            caricaDati(); // ricarica entrambe le tabelle
        } catch (Exception e) {
            labelMessaggio.setText("Errore: " + e.getMessage());
        }
    }

    /**
     * Naviga alla schermata S1 – Panoramica Generale.
     */
    @FXML
    private void handleNavS1() throws IOException {
        S1Controller controller = (S1Controller) App.setRootAndGetController("s1");
        if (controller != null && facade != null) {
            controller.setFacade(facade);
            controller.caricaDati();
        }
    }

    /**
     * Naviga alla schermata S3 – Dettaglio Bobine con Filtri.
     */
    @FXML
    private void handleNavS3() throws IOException {
        S3Controller controller = App.setRootAndGetController("s3");
        if (controller != null && facade != null) {
            controller.setFacade(facade);
        }
    }

    /**
     * Torna alla schermata S1 – Panoramica Generale.
     */
    @FXML
    private void handleTornaS1() throws IOException {
        handleNavS1();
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
        private final String residuoBobine;

        public StampaRiepilogoS2(Long id, String nome, String esito, String pesoTotale) {
            this.id = id;
            this.nome = nome;
            this.esito = esito;
            this.pesoTotale = pesoTotale;
            this.bobineUsate = "-";
            this.residuoBobine = "-";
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

        public String getResiduoBobine() {
            return residuoBobine;
        }
    }
}
