package com.printlab.app;

import com.printlab.model.Filamento;
import com.printlab.model.enums.Materiale;
import com.printlab.ui.controller.StatoIndicatore;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.GridPane;
import javafx.util.Callback;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller JavaFX della schermata {@code S3 – Dettaglio Bobine con Filtri}.
 * <p>
 * Layout coerente con {@code docs/SPEC.md} (sezione 4):
 * <ul>
 *   <li><b>Card sinistra</b>: barra filtri (nome, marca, materiale) con ricerca live,
 *       tabella bobine con colonne Nome/Marca/Colore/Materiale/Peso Originale/Peso Residuo/Peso Consumato/Azioni,
 *       e context menu (tasto destro) per l'eliminazione della bobina.</li>
 *   <li><b>Card centro</b>: form di modifica della bobina selezionata (nome, marca, colore,
 *       materiale, peso originale, peso residuo, soglia allarme) con pulsanti "Salva Modifiche"
 *       ed "Elimina Bobina", oltre a statistiche rapide (totale bobine, residuo totale, sotto soglia).</li>
 * </ul>
 * <p>
 * Il controller comunica con il backend tramite {@link PrintLabClient} e
 * {@link EsecutoreAsincrono} (pattern client-server REST puro).
 *
 * @see PrintLabClient
 * @see EsecutoreAsincrono
 * @see StatoIndicatore
 */
public class S3Controller implements Initializable {

    // ------------------------------------------------------------------
    // Componenti UI (injected da FXML)
    // ------------------------------------------------------------------

    @FXML
    private TextField fieldFiltroNome;

    @FXML
    private TextField fieldFiltroMarca;

    @FXML
    private ComboBox<Materiale> comboFiltroMateriale;

    @FXML
    private Button btnApplicaFiltri;

    @FXML
    private Button btnPulisciFiltri;

    @FXML
    private Label labelConteggioFiltro;

    @FXML
    private TableView<FilamentoRiga> tabellaBobine;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobineNome;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobineMarca;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobineColore;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobineMateriale;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobinePesoOrig;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobinePesoRes;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobinePesoCons;

    @FXML
    private TableColumn<FilamentoRiga, String> colBobineAzioni;

    @FXML
    private GridPane gridModifica;

    @FXML
    private TextField fieldModNome;

    @FXML
    private TextField fieldModMarca;

    @FXML
    private TextField fieldModColore;

    @FXML
    private ComboBox<Materiale> comboModMateriale;

    @FXML
    private TextField fieldModPesoOrig;

    @FXML
    private TextField fieldModPesoRes;

    @FXML
    private TextField fieldModSoglia;

    @FXML
    private Button btnSalvaModifiche;

    @FXML
    private Button btnEliminaBobina;

    @FXML
    private Label labelMessaggioDettaglio;

    @FXML
    private Button btnNavS1;

    @FXML
    private Button btnNavS2;

    @FXML
    private Button btnNavS3;

    @FXML
    private Button btnTornaS1;

    @FXML
    private Button btnNuovaStampaDaBobina;

    @FXML
    private Label labelStatTotale;

    @FXML
    private Label labelStatResiduo;

    @FXML
    private Label labelStatSottoSoglia;

    // ------------------------------------------------------------------
    // Dipendenze
    // ------------------------------------------------------------------

    private final PrintLabClient client = new PrintLabClient();
    private final List<Filamento> filamentiTutti = new ArrayList<>();
    private final ObservableList<FilamentoRiga> righeVisibili = FXCollections.observableArrayList();
    private FilamentoRiga rigaSelezionata;

    // Context menu per eliminazione (RF-9, tasto destro sulla riga)
    private final ContextMenu contextMenu = new ContextMenu();

    // ------------------------------------------------------------------
    // Inizializzazione
    // ------------------------------------------------------------------

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Configura colonne tabella bobine
        colBobineNome.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("nome"));
        colBobineMarca.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("marca"));
        colBobineColore.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("colore"));
        colBobineMateriale.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("materiale"));
        colBobinePesoOrig.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("pesoOriginale"));
        colBobinePesoRes.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("pesoResiduo"));
        colBobinePesoCons.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("pesoConsumato"));

        // Colonna azioni con pulsante Elimina
        colBobineAzioni.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("azioni"));
        colBobineAzioni.setCellFactory(new Callback<TableColumn<FilamentoRiga, String>, TableCell<FilamentoRiga, String>>() {
            @Override
            public TableCell<FilamentoRiga, String> call(TableColumn<FilamentoRiga, String> param) {
                return new TableCell<FilamentoRiga, String>() {
                    private final Button btnElimina = new Button("Elimina");

                    {
                        btnElimina.getStyleClass().add("button-outlined");
                        btnElimina.setOnAction(new javafx.event.EventHandler<javafx.event.ActionEvent>() {
                            @Override
                            public void handle(javafx.event.ActionEvent event) {
                                FilamentoRiga riga = getItem() != null ? getTableView().getItems().get(getIndex()) : null;
                                if (riga != null) {
                                    eliminaBobina(riga.getFilamento().getId());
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
                            setGraphic(btnElimina);
                            setText(null);
                        }
                    }
                };
            }
        });

        // Selezione riga: carica il form di modifica
        tabellaBobine.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            rigaSelezionata = newVal;
            btnEliminaBobina.setDisable(newVal == null);
            btnNuovaStampaDaBobina.setDisable(newVal == null);
            if (newVal != null) {
                caricaFormModifica(newVal.getFilamento());
            } else {
                pulisciFormModifica();
            }
        });

        // Context menu su ogni riga per eliminazione (tasto destro)
        tabellaBobine.setRowFactory(new Callback<TableView<FilamentoRiga>, TableRow<FilamentoRiga>>() {
            @Override
            public TableRow<FilamentoRiga> call(TableView<FilamentoRiga> param) {
                final TableRow<FilamentoRiga> row = new TableRow<>();
                final MenuItem itemElimina = new MenuItem("Elimina Bobina");
                itemElimina.setOnAction(new javafx.event.EventHandler<javafx.event.ActionEvent>() {
                    @Override
                    public void handle(javafx.event.ActionEvent event) {
                        FilamentoRiga riga = row.getItem();
                        if (riga != null) {
                            eliminaBobina(riga.getFilamento().getId());
                        }
                    }
                });
                contextMenu.getItems().setAll(itemElimina);
                row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                        .then((ContextMenu) null)
                        .otherwise(contextMenu)
                );
                row.setOnMousePressed(new javafx.event.EventHandler<javafx.scene.input.MouseEvent>() {
                    @Override
                    public void handle(javafx.scene.input.MouseEvent event) {
                        if (event.getButton() == MouseButton.SECONDARY && !row.isEmpty()) {
                            tabellaBobine.getSelectionModel().select(row.getIndex());
                            rigaSelezionata = row.getItem();
                            caricaFormModifica(rigaSelezionata.getFilamento());
                            contextMenu.show(row, event.getScreenX(), event.getScreenY());
                        }
                    }
                });
                return row;
            }
        });

        // Filtri live mentre l'utente digita (Nome e Marca)
        fieldFiltroNome.textProperty().addListener((obs, oldVal, newVal) -> applicaFiltri());
        fieldFiltroMarca.textProperty().addListener((obs, oldVal, newVal) -> applicaFiltri());
        comboFiltroMateriale.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> applicaFiltri());

        // Popola combo filtro materiale
        comboFiltroMateriale.setItems(FXCollections.observableArrayList(List.of(Materiale.values())));
        comboModMateriale.setItems(FXCollections.observableArrayList(List.of(Materiale.values())));

        // Carica i dati dal backend appena si apre la schermata
        caricaDati();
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
                filamentiTutti.clear();
                filamentiTutti.addAll(filamenti);
                applicaFiltri();
                aggiornaStatistiche();
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                labelMessaggioDettaglio.setText("Errore caricamento filamenti: " + errore);
            }
        });
    }

    private void applicaFiltri() {
        String filtroNome = fieldFiltroNome.getText();
        String filtroMarca = fieldFiltroMarca.getText();
        Materiale filtroMat = comboFiltroMateriale.getValue();

        righeVisibili.clear();
        for (Filamento f : filamentiTutti) {
            boolean corrisponde = true;

            if (filtroNome != null && !filtroNome.isBlank()) {
                String nome = f.getNome() != null ? f.getNome() : "";
                if (!nome.toLowerCase().contains(filtroNome.toLowerCase())) {
                    corrisponde = false;
                }
            }

            if (corrisponde && filtroMarca != null && !filtroMarca.isBlank()) {
                String marca = f.getMarca() != null ? f.getMarca() : "";
                if (!marca.toLowerCase().contains(filtroMarca.toLowerCase())) {
                    corrisponde = false;
                }
            }

            if (corrisponde && filtroMat != null) {
                if (f.getMateriale() != filtroMat) {
                    corrisponde = false;
                }
            }

            if (corrisponde) {
                righeVisibili.add(new FilamentoRiga(f));
            }
        }

        tabellaBobine.setItems(righeVisibili);
        labelConteggioFiltro.setText(righeVisibili.size() + " bobine");
    }

    private void aggiornaStatistiche() {
        int totale = filamentiTutti.size();
        BigDecimal residuoTotale = BigDecimal.ZERO;
        int sottoSoglia = 0;

        for (Filamento f : filamentiTutti) {
            if (f.getPesoResiduo() != null) {
                residuoTotale = residuoTotale.add(f.getPesoResiduo());
            }
            if (f.isSottoSogliaAllarme()) {
                sottoSoglia++;
            }
        }

        labelStatTotale.setText(String.valueOf(totale));
        labelStatResiduo.setText(residuoTotale.toString());
        labelStatSottoSoglia.setText(String.valueOf(sottoSoglia));
    }

    // ------------------------------------------------------------------
    // Form modifica
    // ------------------------------------------------------------------

    private void caricaFormModifica(Filamento filamento) {
        fieldModNome.setText(filamento.getNome() != null ? filamento.getNome() : "");
        fieldModMarca.setText(filamento.getMarca() != null ? filamento.getMarca() : "");
        fieldModColore.setText(filamento.getColore() != null ? filamento.getColore() : "");
        comboModMateriale.setValue(filamento.getMateriale());
        fieldModPesoOrig.setText(filamento.getPesoOriginale() != null ? filamento.getPesoOriginale().toString() : "");
        fieldModPesoRes.setText(filamento.getPesoResiduo() != null ? filamento.getPesoResiduo().toString() : "");
        fieldModSoglia.setText(filamento.getSogliaAllarme() != null ? filamento.getSogliaAllarme().toString() : "");
        labelMessaggioDettaglio.setText("");
    }

    private void pulisciFormModifica() {
        fieldModNome.clear();
        fieldModMarca.clear();
        fieldModColore.clear();
        comboModMateriale.setValue(null);
        fieldModPesoOrig.clear();
        fieldModPesoRes.clear();
        fieldModSoglia.clear();
        labelMessaggioDettaglio.setText("");
    }

    // ------------------------------------------------------------------
    // Azioni UI
    // ------------------------------------------------------------------

    /**
     * Gestisce il pulsante "Applica Filtri".
     */
    @FXML
    private void handleApplicaFiltri() {
        applicaFiltri();
    }

    /**
     * Gestisce il pulsante "Pulisci Filtri".
     */
    @FXML
    private void handlePulisciFiltri() {
        fieldFiltroNome.clear();
        fieldFiltroMarca.clear();
        comboFiltroMateriale.setValue(null);
        applicaFiltri();
    }

    /**
     * Gestisce il pulsante "Salva Modifiche" sulla bobina selezionata (RF-8).
     */
    @FXML
    private void handleSalvaModifiche() {
        if (rigaSelezionata == null) {
            return;
        }

        final Filamento filamento = rigaSelezionata.getFilamento();

        filamento.setNome(fieldModNome.getText());
        filamento.setMarca(fieldModMarca.getText());
        filamento.setColore(fieldModColore.getText());
        filamento.setMateriale(comboModMateriale.getValue());

        String pesoOrigTxt = fieldModPesoOrig.getText();
        filamento.setPesoOriginale(pesoOrigTxt != null && !pesoOrigTxt.isBlank() ? new BigDecimal(pesoOrigTxt) : null);

        String pesoResTxt = fieldModPesoRes.getText();
        filamento.setPesoResiduo(pesoResTxt != null && !pesoResTxt.isBlank() ? new BigDecimal(pesoResTxt) : null);

        String sogliaTxt = fieldModSoglia.getText();
        filamento.setSogliaAllarme(sogliaTxt != null && !sogliaTxt.isBlank() ? new BigDecimal(sogliaTxt) : null);

        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<Filamento>() {
            @Override
            public Filamento call() throws Exception {
                return client.aggiornaFilamento(filamento.getId(), filamento);
            }
        }, new java.util.function.Consumer<Filamento>() {
            @Override
            public void accept(Filamento aggiornato) {
                labelMessaggioDettaglio.setText("Bobina aggiornata");
                caricaDati();
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                labelMessaggioDettaglio.setText("Errore: " + errore);
            }
        });
    }

    /**
     * Gestisce l'eliminazione della bobina (RF-9, 30 giorni di blocco).
     */
    private void eliminaBobina(Long idFilamento) {
        if (idFilamento == null) {
            return;
        }

        EsecutoreAsincrono.esegui(new java.util.concurrent.Callable<Void>() {
            @Override
            public Void call() throws Exception {
                client.eliminaFilamento(idFilamento);
                return null;
            }
        }, new java.util.function.Consumer<Void>() {
            @Override
            public void accept(Void unused) {
                labelMessaggioDettaglio.setText("Bobina eliminata");
                pulisciFormModifica();
                rigaSelezionata = null;
                caricaDati();
            }
        }, new java.util.function.Consumer<String>() {
            @Override
            public void accept(String errore) {
                if (errore != null && errore.contains("409")) {
                    labelMessaggioDettaglio.setText("Impossibile eliminare: esistono stampe associate");
                } else {
                    labelMessaggioDettaglio.setText("Errore: " + errore);
                }
            }
        });
    }

    /**
     * Gestisce il pulsante "Elimina Bobina" nel form dettaglio.
     */
    @FXML
    private void handleEliminaBobina() {
        if (rigaSelezionata != null) {
            eliminaBobina(rigaSelezionata.getFilamento().getId());
        }
    }

    /**
     * Naviga alla schermata S1 – Panoramica Generale.
     */
    @FXML
    private void handleNavS1() throws IOException {
        App.setRoot("s1");
    }

    /**
     * Naviga alla schermata S2 – Aggiungi Stampa / Visualizza Stampe,
     * pre-selezionando la bobina attualmente selezionata in S3 se presente.
     */
    @FXML
    private void handleNavS2() throws IOException {
        S2Controller controller = App.setRootAndGetController("s2");
        if (controller != null && rigaSelezionata != null) {
            controller.selezionaFilamentoIniziale(rigaSelezionata.getFilamento());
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
     * Apre la schermata S2 – Nuova Stampa partendo dalla bobina selezionata.
     */
    @FXML
    private void handleNuovaStampaDaBobina() throws IOException {
        if (rigaSelezionata == null) {
            return;
        }
        S2Controller controller = App.setRootAndGetController("s2");
        if (controller != null) {
            controller.selezionaFilamentoIniziale(rigaSelezionata.getFilamento());
        }
    }

    // ------------------------------------------------------------------
    // Classe interna: riga di bobina per la tabella
    // ------------------------------------------------------------------

    public static class FilamentoRiga {
        private final Filamento filamento;

        public FilamentoRiga(Filamento filamento) {
            this.filamento = filamento;
        }

        public Filamento getFilamento() {
            return filamento;
        }

        public String getNome() {
            return filamento.getNome() != null ? filamento.getNome() : "-";
        }

        public String getMarca() {
            return filamento.getMarca() != null ? filamento.getMarca() : "-";
        }

        public String getColore() {
            return filamento.getColore() != null ? filamento.getColore() : "-";
        }

        public String getMateriale() {
            return filamento.getMateriale() != null ? filamento.getMateriale().toString() : "-";
        }

        public String getPesoOriginale() {
            return filamento.getPesoOriginale() != null ? filamento.getPesoOriginale().toString() : "0";
        }

        public String getPesoResiduo() {
            return filamento.getPesoResiduo() != null ? filamento.getPesoResiduo().toString() : "0";
        }

        public String getPesoConsumato() {
            return filamento.getPesoConsumatoTotale() != null ? filamento.getPesoConsumatoTotale().toString() : "0";
        }

        public String getAzioni() {
            return "Elimina";
        }
    }
}
