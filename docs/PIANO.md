# Piano di Sviluppo PrintLab

Questo documento definisce i task di sviluppo per l'applicazione PrintLab (JavaFX + Spring Boot), suddivisi in unità chiudibili in una singola sessione di lavoro. Ogni task elenca i Requisiti Funzionali (RF) e le Regole di Business (RB) implementati/rispettati.

---

## Legenda
- **[x]** Task completato e allineato al codice reale
- **[ ]** Task da eseguire (Fase 10 - Testing)
- **RF**: Requisito Funzionale (da SPEC.md)
- **RB**: Regola di Business (da SPEC.md)

---

## FASE 1: Setup Progetto e Configurazione

### [x] Task 1.1 - Inizializzazione progetto Spring Boot + JavaFX
- **Descrizione**: Creare struttura progetto Maven/Gradle con dipendenze Spring Boot 3.x, JavaFX, MySQL Driver, JPA/Hibernate, Jackson, validation API. I due moduli (`service` e `app`) devono compilare ed eseguirsi in modo indipendente.
- **File da creare**: `pom.xml` / `build.gradle`, struttura directory `src/main/java`, `src/main/resources`
- **RF**: RF-16 (health check endpoint base)
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 1.2 - Configurazione database MySQL e application.properties
- **Descrizione**: Configurare `src/main/resources/application.properties` con datasource MySQL, JPA/Hibernate DDL (validate/update), porta server 8080, proprietà LLM (`llm.base-url`, `llm.model`). La chiave API `llm.api-key` va solo nel file esterno `service/config/application.properties` (escluso da Git).
- **File da creare/modificare**: `application.properties`, `service/config/application.properties` (esterno, non versionato)
- **RF**: RF-15, RF-16
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 1.3 - Creazione file dati iniziali `data/initial-data.json`
- **Descrizione**: Creare file JSON in `src/main/resources/data/initial-data.json` con bobine di esempio (PLA, ABS, PETG, TPU) e stampe di esempio collegate, con pesi coerenti tra filamenti, stampe e relazioni.
- **File da creare**: `src/main/resources/data/initial-data.json`
- **RF**: RF-15
- **RB**: Nessuna
- **Sessione**: 1

---

## FASE 2: Entità JPA e Repository (Data Layer)

### [x] Task 2.1 - Entità Filamento (Bobina)
- **Descrizione**: Implementare entità JPA `Filamento` con tutti i campi, enum `Materiale`, validazioni Bean Validation (@NotNull, @Min, @Max), campi calcolati, listener per `ultima_modifica`. Tipi numerici `BigDecimal` per i pesi.
- **File da creare**: `com.printlab.model.Filamento`, `com.printlab.model.enums.Materiale`
- **RF**: RF-1, RF-2, RF-8, RF-9, RF-12, RF-13
- **RB**: RB-1, RB-4, RB-6 (campi di supporto)
- **Sessione**: 1

### [x] Task 2.2 - Entità Stampa3D
- **Descrizione**: Implementare entità JPA `Stampa3D` con tutti i campi, enum `EsitoStampa` (9 valori), enum `ProblemaComune` (8 valori RF-14), campo JSON per diagnosi LLM (`llm_diagnosis_json`).
- **File da creare**: `com.printlab.model.Stampa3D`, `com.printlab.model.enums.EsitoStampa`, `com.printlab.model.enums.ProblemaComune`
- **RF**: RF-3, RF-4, RF-5, RF-6, RF-10, RF-14
- **RB**: Nessuna direttamente (supporta RB-1, RB-2, RB-3 via associazioni)
- **Sessione**: 1

### [x] Task 2.3 - Entità StampaFilamento (Associazione)
- **Descrizione**: Implementare entità JPA `StampaFilamento` con chiavi composte, validazione peso > 0, indici JPA, constraint univoco su (id_stampa, id_filamento). È il ponte molti-a-molti tra stampe e filamenti.
- **File da creare**: `com.printlab.model.StampaFilamento`
- **RF**: RF-3 (supporto multi-bobina per stampa)
- **RB**: RB-1, RB-2, RB-3, RB-5, RB-6 (dati base per calcoli)
- **Sessione**: 1

### [x] Task 2.4 - Repository JPA
- **Descrizione**: Creare `FilamentoRepository`, `StampaRepository`, `StampaFilamentoRepository` con query custom per filtri (RF-10), statistiche materiale (RB-5, SQL nativo con subquery), percentuale utilizzo (RB-6), associazioni recenti (30 giorni).
- **File da creare**: 3 repository in `com.printlab.repository` + `ConsumoMaterialeDto` in `com.printlab.repository.dto`
- **RF**: RF-2, RF-4, RF-10, RF-11
- **RB**: RB-5, RB-6 (query di aggregazione)
- **Sessione**: 1

---

## FASE 3: Validazione Business Rules - Chain of Responsibility

### [x] Task 3.1 - Infrastructure Chain of Responsibility
- **Descrizione**: Creare classi base `ValidationHandler`, `ValidationContext` (con `FilamentoConsumo` e allarmi RB-4), `ValidationException` con codici HTTP (422, 409), interfaccia handler.
- **File da creare**: `com.printlab.validation.*` (package chain, handler, exception, context)
- **RF**: RF-3 (validazione salvataggio stampa)
- **RB**: RB-1, RB-2, RB-3, RB-4 (infrastruttura per validazione)
- **Sessione**: 1

### [x] Task 3.2 - Handler RB-2: Controllo peso consumato ≤ residuo disponibile
- **Descrizione**: Implementare `Rb2Handler` che valida per ogni bobina selezionata: `peso_consumato_richiesto <= peso_residuo_attuale`. Se fallisce → `ValidationException` con codice 422.
- **File da creare**: `com.printlab.validation.handler.Rb2Handler`
- **RF**: RF-3
- **RB**: **RB-2** (implementazione diretta)
- **Sessione**: 1

### [x] Task 3.3 - Handler RB-3: Controllo somma pesi ≤ peso totale bobine associate
- **Descrizione**: Implementare `Rb3Handler` che valida: `Somma(peso_consumato per stampa) <= Somma(peso_originale bobine associate)`. Se fallisce → `ValidationException` con codice 409.
- **File da creare**: `com.printlab.validation.handler.Rb3Handler`
- **RF**: RF-3
- **RB**: **RB-3** (implementazione diretta)
- **Sessione**: 1

### [x] Task 3.4 - Handler RB-1: Aggiornamento automatico peso residuo e consumato totale
- **Descrizione**: Implementare `Rb1Handler` che aggiorna `peso_residuo`, `peso_consumato_totale`, `percentuale_utilizzo` della bobina dopo le validazioni.
- **File da creare**: `com.printlab.validation.handler.Rb1Handler`
- **RF**: RF-3
- **RB**: **RB-1** (implementazione diretta)
- **Sessione**: 1

### [x] Task 3.5 - Handler RB-4: Controllo soglia allarme
- **Descrizione**: Implementare `Rb4Handler` che verifica se `peso_residuo < soglia_allarme` dopo l'aggiornamento e registra i filamenti sotto soglia in `ValidationContext`.
- **File da creare**: `com.printlab.validation.handler.Rb4Handler`
- **RF**: RF-12, RF-13
- **RB**: **RB-4** (implementazione diretta)
- **Sessione**: 1

### [x] Task 3.6 - Assemblaggio catena validazione e integrazione service
- **Descrizione**: Configurare `PrintValidationChain` con ordine: RB-2 → RB-3 → RB-1 → RB-4. Integrare nello `StampaService` per uso in `salvaStampa()`.
- **File da modificare**: `PrintValidationChain`, `StampaService`
- **RF**: RF-3
- **RB**: RB-1, RB-2, RB-3, RB-4 (catena completa)
- **Sessione**: 1

---

## FASE 4: Pattern Observer - Notifiche Livello Basso (rimossa in refactoring)

### [x] Task 4.1 - Infrastructure Observer (rimossa)
- **Descrizione**: Creare `FilamentoObserver` interface, `FilamentoEvent`, `ObservationManager`.
- **File da creare**: `com.printlab.observer.*` (poi rimosso)
- **RF**: RF-12, RF-13
- **RB**: RB-4 (infrastruttura notifica)
- **Sessione**: 1

### [x] Task 4.2 - FilamentoObservable (Subject) (rimosso)
- **Descrizione**: Avvolgere entità `Filamento` per notificare cambiamenti su `peso_residuo` e `soglia_allarme`.
- **File da creare**: `com.printlab.model.observable.FilamentoObservable` (poi rimosso)
- **RF**: RF-12, RF-13
- **RB**: RB-4
- **Sessione**: 1

### [x] Task 4.3 - Observer nei Controller UI (S1, S2, S3) (rimosso)
- **Descrizione**: Implementare `FilamentoObserver` nei controller UI con logica indicatori visivi.
- **File da modificare**: controller in `com.printlab.ui.controller` (poi rimossi)
- **RF**: RF-12, RF-13
- **RB**: RB-4
- **Sessione**: 1

> **Nota di stato (refactoring)**: La Fase 4 è stata implementata inizialmente ma è stata poi rimossa dopo il disaccoppiamento client-server REST. Le schermate JavaFX ricaricano i dati dal backend via `PrintLabClient` a ogni cambio di vista e dopo ogni scrittura, rendendo ridondanti le notifiche Observer. La regola RB-4 è ora gestita da `Rb4Handler` (backend, Chain of Responsibility) e da `Filamento.getStatoIndicatore()` / `isSottoSogliaAllarme()` (client, calcolo diretto negli indicatori visivi). Lato client resta il package `com.printlab.app.observer` (ereditato, non più usato attivamente).

---

## FASE 5: Pattern Facade - Interfaccia Unificata

### [x] Task 5.1 - PrintLabFacade (Core)
- **Descrizione**: Implementare `PrintLabFacade` lato server con metodi: `inizializzaDatabase()`, `inizializzaDatabaseManuale()`, `caricaFilamenti()`, `salvaStampa()`, `eliminaBobina()`, `cercaStampe()`, `trovaFilamentoPerId()`, `salvaFilamento()`, `aggiornaFilamento()`, `trovaTuttiStampe()`, `trovaStampaPerId()`, `getStatoSalute()`, `isLlmConfigurato()`, `ottieniConsumoMateriale()`, `ottieniPercentualeFilamento()`. Nasconde la complessità backend delegando a `FilamentoService` e `StampaService`.
- **File da creare**: `com.printlab.facade.PrintLabFacade`
- **RF**: RF-1, RF-2, RF-3, RF-4, RF-8, RF-9, RF-10, RF-11, RF-15, RF-16
- **RB**: RB-1, RB-2, RB-3, RB-4, RB-5, RB-6 (orchestra tutti)
- **Sessione**: 1

### [x] Task 5.2 - FilamentoService (CRUD + Business)
- **Descrizione**: Implementare service filamenti: CRUD completo, validazione nome univoco, calcolo campi derivati (`pesoResiduo`, `pesoConsumatoTotale`, `percentualeUtilizzo`), soglia allarme default 100g, inizializzazione da JSON, eliminazione con controllo stampe recenti (30 giorni).
- **File da creare**: `com.printlab.service.FilamentoService`
- **RF**: RF-1, RF-2, RF-8, RF-9, RF-15
- **RB**: RB-4 (soglia allarme), RB-6 (percentuale)
- **Sessione**: 1

### [x] Task 5.3 - StampaService (CRUD + Validazione + Filtri)
- **Descrizione**: Implementare service stampe: creazione con `PrintValidationChain` e calcolo `consumoTotaleFilamento` prima del salvataggio, lettura con filtri RF-10 (nome, esito, materiale, date), dettaglio stampa, consumo totale.
- **File da creare**: `com.printlab.service.StampaService`
- **RF**: RF-3, RF-4, RF-10
- **RB**: RB-1, RB-2, RB-3 (tramite chain), RB-5 (dati per statistiche)
- **Sessione**: 1

---

## FASE 6: Pattern Reflection - Diagnosi LLM

### [x] Task 6.1 - DTO e Client NVIDIA LLM
- **Descrizione**: Creare `DiagnosisRequest`, `DiagnosisResponse` DTO (campi JSON `snake_case` con `@SerializedName` + `@JsonProperty`), `NvidiaLlmClient` (HTTP client Gson + `RestTemplate`, auth con `llm.api-key`, thinking disabilitato, timeout connect 10s / read 30s), `LlmClientException`.
- **File da creare**: `com.printlab.llm.dto.*`, `com.printlab.llm.client.*`
- **RF**: RF-5, RF-6, RF-7, RF-14
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 6.2 - DiagnosisGenerator (Generatore)
- **Descrizione**: Implementare `DiagnosisGenerator` che costruisce prompt contestuale (stampa + problema + materiale bobine) e chiama `NvidiaLlmClient`, con overload che accetta feedback per la revisione del prompt.
- **File da creare**: `com.printlab.llm.DiagnosisGenerator`
- **RF**: RF-5, RF-6, RF-14
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 6.3 - DiagnosisValidator (Validatore/Critico)
- **Descrizione**: Implementare `DiagnosisValidator` che verifica schema JSON completo (`problema`, `gravita`, `soluzione`, `cause_possibili`, `azioni_consigliate`, `parametri_raccomandati` con 5 sottocampi), coerenza parametri vs materiale (PLA vs ABS, ecc.) e range fisici plausibili. Restituisce `DiagnosisValidationResult` con esito e lista errori.
- **File da creare**: `com.printlab.llm.DiagnosisValidator`
- **RF**: RF-5, RF-6, RF-7, RF-14
- **RB**: Nessuna (ma coerenza materiale)
- **Sessione**: 1

### [x] Task 6.4 - DiagnosisReflectionLoop (Ciclo Reflection) + DiagnosisFallback
- **Descrizione**: Implementare `DiagnosisReflectionLoop` con max 3 iterazioni: Generatore → Validatore → se non valido invia feedback specifico al Generatore → ripeti. Se esaurito/errore → `DiagnosisFallback` con risposta amichevole (RF-7).
- **File da creare**: `com.printlab.llm.DiagnosisReflectionLoop`, `com.printlab.llm.DiagnosisFallback`
- **RF**: RF-5, RF-6, RF-7 (fallback amichevole)
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 6.5 - LlmDiagnosisService (Orchestratore)
- **Descrizione**: Implementare `LlmDiagnosisService` che coordina il flusso completo: recupera materiale della stampa, esegue `DiagnosisReflectionLoop`, salva `llm_diagnosis_json` su `Stampa3D` se valida, restituisce risposta strutturata o fallback amichevole.
- **File da creare**: `com.printlab.llm.LlmDiagnosisService`
- **RF**: RF-5, RF-6, RF-7, RF-14
- **RB**: Nessuna
- **Sessione**: 1

---

## FASE 7: REST Controllers (API Endpoints)

### [x] Task 7.1 - HealthController (GET /health)
- **Descrizione**: Implementare endpoint `GET /health` che restituisce `{"stato":"ok","record":{"bobine",...,"stampe",...,"associazioni":...},"llmConfigurato":...}`. Verifica chiave API NVIDIA configurata.
- **File da creare**: `com.printlab.controller.HealthController`
- **RF**: **RF-16** (implementazione diretta)
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 7.2 - InizializzaController (POST /inizializza) - Inizializzazione MANUALE (bottone)
- **Descrizione**: Implementare endpoint `POST /inizializza` invocato dal pulsante "Inizializza DB" in S1. Comportamento: cancella SEMPRE tutti i dati (tutte le tabelle: `StampaFilamento`, `Stampa3D`, `Filamento`) e li ricarica da `initial-data.json`. Restituisce sempre `200 OK` con `{"record":{"bobine","stampe","associazioni"}}`. Diverso dall'automatico: SEMPRE fa reset completo.
- **File da creare**: `com.printlab.controller.InizializzaController`
- **RF**: **RF-15** (implementazione diretta, modalità manuale)
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 7.3 - FilamentoController (CRUD Filamenti)
- **Descrizione**: Implementare `GET/POST/PUT/DELETE /filamenti` e `GET /filamenti/{id}` con validazioni, codici errore 400/404, risposta completa con tutti i campi (serializzazione Jackson camelCase: `pesoOriginale`, `pesoResiduo`, `pesoConsumatoTotale`, `percentualeUtilizzo`, `sogliaAllarme`, `dataCreazione`, `ultimaModifica`).
- **File da creare**: `com.printlab.controller.FilamentoController`
- **RF**: **RF-1, RF-2, RF-8, RF-9** (implementazione diretta)
- **RB**: RB-4 (soglia in risposta), RB-6 (percentuale in risposta)
- **Sessione**: 1

### [x] Task 7.4 - StampaController (CRUD Stampe + Filtri)
- **Descrizione**: Implementare `GET/POST /stampe` e `GET /stampe/{id}`. POST usa `PrintValidationChain` (errori 422 RB-2, 409 RB-3). Body richiesta `{"nome", "esito", "descrizione", "filamenti":[{"id_filamento","peso_consumato"}]}`. GET supporta filtri query: `nome`, `esito`, `materiale`, `data_inizio`, `data_fine` (ISO 8601).
- **File da creare**: `com.printlab.controller.StampaController`, `com.printlab.controller.dto.StampaCreazioneRequest`, `com.printlab.controller.dto.DiagnosisApiRequest`
- **RF**: **RF-3, RF-4, RF-10** (implementazione diretta)
- **RB**: RB-1, RB-2, RB-3 (tramite chain), RB-5 (dati per statistiche)
- **Sessione**: 1

### [x] Task 7.5 - ConsumoMaterialeController (GET /consumo-materiale)
- **Descrizione**: Implementare endpoint `GET /consumo-materiale` che restituisce array per materiale con `materiale`, `consumoTotale`, `pesoTotaleOriginale`, `residuoTotale` usando query SQL nativa con subquery (`FilamentoRepository.consumoPerMaterialeRaw()`).
- **File da creare**: `com.printlab.controller.ConsumoMaterialeController`
- **RF**: RF-11
- **RB**: **RB-5** (implementazione diretta)
- **Sessione**: 1

### [x] Task 7.6 - PercentualeFilamentoController (GET /filamenti/{id}/percentuale)
- **Descrizione**: Implementare endpoint `GET /filamenti/{id}/percentuale` che restituisce `id`, `nome`, `peso_originale`, `peso_residuo`, `peso_consumato`, `percentuale_utilizzo`, `calcolo_coerente`.
- **File da creare**: `com.printlab.controller.PercentualeFilamentoController`
- **RF**: RF-11
- **RB**: **RB-6** (implementazione diretta)
- **Sessione**: 1

### [x] Task 7.7 - DiagnosisController (POST /api/diagnosis)
- **Descrizione**: Implementare endpoint `POST /api/diagnosis` che accetta `{"id_stampa","problema_comune"}`, invoca `LlmDiagnosisService`, restituisce `200 OK` con diagnosi strutturata o fallback strutturato, `500 Internal Server Error` con `{"errore":"..."}` quando la chiave API NVIDIA non è configurata.
- **File da creare**: `com.printlab.controller.DiagnosisController`
- **RF**: **RF-5, RF-6, RF-7, RF-14** (implementazione diretta)
- **RB**: Nessuna
- **Sessione**: 1

---

## FASE 8: Inizializzazione Automatica all'Avvio

### [x] Task 8.1 - DatabaseInitializer (CommandLineRunner) - Inizializzazione AUTOMATICA all'avvio
- **Descrizione**: Implementare `DatabaseInitializer` (implementa `CommandLineRunner`) che all'avvio del servizio Spring Boot verifica lo stato del database MySQL tramite `PrintLabFacade`:
  - Se il database **NON ESISTE** o il database `Filamento` è **VUOTO**: popola le tabelle da `initial-data.json`.
  - Se il database esiste e **HA GIA' DATI**: lascia invariato (protegge personalizzazioni utente).
- **Distinzione chiave**: modalità **automatica all'avvio** (RF-15, Scenario 3.4 Event 1), diversa dal bottone manuale "Inizializza DB" (Task 7.2) che SEMPRE cancella e ricarica.
- **File da creare**: `com.printlab.service.DatabaseInitializer` (package `com.printlab.service`, NON `com.printlab.config`)
- **RF**: **RF-15** (modalità automatica all'avvio)
- **RB**: Nessuna
- **Sessione**: 1

---

## FASE 9: Interfaccia JavaFX (Client) — comunicazione REST pura con `PrintLabClient`

### [x] Task 9.1 - Setup JavaFX Application e classe principale `App`
- **Descrizione**: Creare `App` (extends `Application`) come shell: `BorderPane` con Top Bar fissa (navbar di navigazione sempre visibile, mai ricreata) e Center che ospita le schermate S1/S2/S3 sostituite a ogni navigazione. Attivazione tema globale scuro AtlantaFX `PrimerDark` prima di creare la `Scene`, caricamento `styles.css`, dimensioni 1180x720, minWidth 960 / minHeight 600. Istanza condivisa di `PrintLabClient` per le chiamate REST al backend Spring Boot.
- **File da creare**: `com.printlab.app.App`, `s1.fxml` (view principale), `styles.css`
- **RF**: RF-16 (app avviabile)
- **RB**: Nessuna
- **Sessione**: 1

### [x] Task 9.2 - Schermata S1 - Panoramica Generale
- **Descrizione**: Implementare `s1.fxml` + `S1Controller` coerente con `docs/SPEC.md` sezione 4:
  - Card sinistra: elenco bobine (ListView) con pallino colorato per stato indicatore (`ROSSO`/`GIALLO`/`VERDE` da `Filamento.getStatoIndicatore()`), nome in grassetto, marca/materiale secondario, progress bar sottile per residuo e testo "Xg / Yg".
  - Card centro: storico stampe 3D (TableView) con colonna esito resa come badge/pill arrotondata.
  - Card destra: colonna Diagnosi AI con menu a tendina "Problema comune" (RF-14), pulsante "Genera diagnosi", area output JSON monospace formattata da `DiagnosiFormatter`, messaggio di stato, pulsante "Inizializza DB".
- **File da creare**: `s1.fxml`, `S1Controller.java`
- **RF**: RF-2, RF-4, RF-5, RF-6, RF-12, RF-13, RF-14, RF-15, RF-16
- **RB**: RB-4 (indicatori visivi), RB-6 (percentuale in vista)
- **Sessione**: 2

### [x] Task 9.3 - Schermata S2 - Aggiungi Stampa / Visualizza Stampe
- **Descrizione**: Implementare `s2.fxml` + `S2Controller`: form registrazione stampa con selezione multi-bobina e campo peso consumato per ciascuna, ComboBox esito (9 valori `EsitoStampa`), pulsante "Salva Stampa" che invoca `PrintLabClient.creaStampa()` con gestione errori `400`/`409`/`422` (RB-2, RB-3), tabella storico stampe con colonne, `selezionaFilamentoIniziale()` per pre-selezionare bobina arrivando da S3.
- **File da creare**: `s2.fxml`, `S2Controller.java`
- **RF**: RF-3, RF-4, RF-10
- **RB**: RB-1, RB-2, RB-3 (validazione form), RB-4 (refresh indicatori)
- **Sessione**: 2

### [x] Task 9.4 - Schermata S3 - Dettaglio Bobine con Filtri
- **Descrizione**: Implementare `s3.fxml` + `S3Controller`: filtri live su nome/marca/materiale, tabella bobine con colonne Nome/Marca/Colore/Materiale/Peso Orig/Peso Res/Peso Cons/Azioni, context menu (tasto destro) per eliminazione (RF-9, blocco se stampe negli ultimi 30 giorni), form modifica bobina con salvataggio (RF-8) e pulsante `+ Nuova Bobina` (dual-mode creazione/modifica), statistiche rapide (totale/residuo/sotto soglia), pulsante apri S2 con bobina pre-selezionata.
- **File da creare**: `s3.fxml`, `S3Controller.java`
- **RF**: RF-1, RF-2, RF-8, RF-9, RF-11
- **RB**: RB-4 (indicatori), RB-5 (statistiche materiale), RB-6 (percentuale per bobina)
- **Sessione**: 2

### [x] Task 9.5 - Navigazione e integrazione client-server
- **Descrizione**: Collegare le 3 schermate tramite navbar nella Top Bar (pulsante attivo stile `accent`, gli altri `button-outlined`). `App` espone `setRoot("s1"|"s2"|"s3")` e `setRootAndGetController()` per il cambio view; gestione `filamentoDaPreselezionare` per passaggio dati S3 → S2. Ogni controller crea/usa la propria istanza `PrintLabClient` e invoca le chiamate REST tramite `EsecutoreAsincrono` (`Task` JavaFX, callback sul JavaFX Application Thread) con `ServizioException` per la gestione errori. **Nessuna iniezione di `PrintLabFacade` nei controller JavaFX** (disaccoppiamento completo app ↔ service).
- **File da modificare**: `App.java`, tutti i controller, `s1.fxml`, `s2.fxml`, `s3.fxml`
- **RF**: Tutte (integrazione end-to-end)
- **RB**: Tutte (orchestrate via `PrintLabClient` → `PrintLabFacade` lato server)
- **Sessione**: 1

---

## FASE 10: Testing e Validazione — da eseguire

### [ ] Task 10.1 - Test Unitari Chain of Responsibility + Service su H2 (modulo `/service`)
- **Descrizione**: Scrivere test JUnit 5 per il modulo `/service`, tutti **SENZA connessione al modello linguistico NVIDIA** (mock obbligatorio):
  - **Chain of Responsibility (test puri, senza contesto Spring)**: ogni handler singolarmente (`Rb1Handler`, `Rb2Handler`, `Rb3Handler`, `Rb4Handler`) e catena completa `PrintValidationChain` con vari scenari (successo, RB-2 fallisce → 422, RB-3 fallisce → 409).
  - **Service layer su database H2 in memoria** (`com.h2database:h2`, `<scope>test</scope>`, `service/src/test/resources/application.properties` con `MODE=MySQL`): `@SpringBootTest` su `PrintLabFacade`, `FilamentoService`, `StampaService`, `DatabaseInitializer` (package `com.printlab.service`, **NON** `com.printlab.config`).
  - **Business Rules (RB1-RB6)**: RB-1 peso residuo aggiornato, RB-2 blocco 422, RB-3 blocco 409, RB-4 allerta soglia default 100g, RB-5 consumo cumulativo per materiale, RB-6 percentuale e `calcolo_coerente`.
  - **Inizializzazione (RF-15)**: `DatabaseInitializer` (DB vuoto → popola, DB con dati → non fa nulla), `InizializzaController` (sempre reset completo).
  - **Mock LLM**: `NvidiaLlmClient` mockato per tutti i test che coinvolgono diagnosi.
  - **Esecuzione**: `cd /service && mvn test`
- **File da creare**: test in `/service/src/test/java/com/printlab/service`, `/service/src/test/java/com/printlab/validation`, `/service/src/test/resources/application.properties`
- **RF**: RF-1, RF-3, RF-5, RF-8, RF-9, RF-15
- **RB**: **RB-1, RB-2, RB-3, RB-4, RB-5, RB-6** (copertura completa)
- **Sessione**: 1

### [ ] Task 10.2 - Test Unitari pattern Reflection LLM (modulo `/service`)
- **Descrizione**: Almeno un test unitario dedicato alla funzionalità LLM che **NON si connette al modello reale NVIDIA**, ma usa una risposta simulata (mock):
  - Package `com.printlab.llm` (**NON** `com.printlab.service.llm`).
  - `DiagnosisValidator` testato in isolamento (schema JSON, coerenza parametri vs materiale es. temperature PLA vs ABS, range fisici plausibili).
  - `NvidiaLlmClient` mockato (nessuna chiamata HTTP reale).
  - Verificare ciclo Generatore → Validatore → Revisione (max 3 iterazioni) e fallback amichevole (RF-7) quando validazione fallisce dopo max tentativi.
  - **Esecuzione**: `cd /service && mvn test`
- **File da creare**: test in `/service/src/test/java/com/printlab/llm`
- **RF**: **RF-5, RF-6, RF-7, RF-14** (diagnosi LLM con mock)
- **RB**: Nessuna
- **Sessione**: 1

### [ ] Task 10.3 - Test Integrazione API Spring Boot (modulo `/service`)
- **Descrizione**: Test endpoint REST completi per il modulo Spring Boot, tutti **SENZA connessione al modello linguistico NVIDIA** (mock `NvidiaLlmClient`):
  - `@SpringBootTest` + `@AutoConfigureMockMvc` + **`MockMvc`** su database H2 in memoria (riferimento a REST Assured rimosso).
  - `@MockitoBean NvidiaLlmClient` per isolare l'LLM.
  - Endpoint coperti: `GET /health` (conteggio record, `llmConfigurato` anche senza chiave API), `POST /inizializza`, `/filamenti` CRUD (validazioni 400/404), `/stampe` CRUD + filtri (nome, esito, materiale, date) + validazione catena (422 RB-2, 409 RB-3), `GET /consumo-materiale` (RB-5), `GET /filamenti/{id}/percentuale` (RB-6 + `calcolo_coerente`), `POST /api/diagnosis` (successo con mock, fallback, 500 senza chiave API).
  - **Esecuzione**: `cd /service && mvn test`
- **File da creare**: test in `/service/src/test/java/com/printlab/controller`
- **RF**: RF-3, RF-4, RF-5, RF-6, RF-7, RF-10, RF-11, RF-14, RF-15, RF-16
- **RB**: RB-1, RB-2, RB-3, RB-4, RB-5, RB-6
- **Sessione**: 1

### [ ] Task 10.4 - Test Unitari JavaFX (modulo `/app`, puri JUnit 5, nessun TestFX)
- **Descrizione**: Scrivere test JUnit 5 per il modulo `/app`, **diversi dai test Spring Boot**, tutti **SENZA backend né LLM reali** (e senza TestFX, rimosso completamente):
  - **Modelli client**: `Filamento`, `Stampa3D`, enum `EsitoStampa` (9 valori), enum `ProblemaComune` (8 valori RF-14), enum `Materiale`, indicatori `ROSSO`/`GIALLO`/`VERDE` da `Filamento.getStatoIndicatore()`.
  - `DiagnosiFormatter.costruisciNodi(...)` (formattazione JSON diagnosi in nodi `Text`).
  - `PrintLabClient` testato tramite server HTTP fittizio del JDK (`com.sun.net.httpserver.HttpServer`) su porta effimera, che simula le risposte del backend; nessuna connessione a backend o LLM reali.
  - Dipendenze approvate: `org.junit.jupiter:junit-jupiter` e `maven-surefire-plugin` (`<scope>test</scope>`) in `app/pom.xml`. Vietato aggiungere TestFX, REST Assured o Lombok.
  - **Esecuzione**: `cd /app && mvn test`
- **File da creare**: test in `/app/src/test/java/com/printlab/app`
- **RF**: RF-1, RF-2, RF-3, RF-4, RF-5, RF-6, RF-8, RF-9, RF-10, RF-11, RF-12, RF-13, RF-14, RF-15, RF-16
- **RB**: RB-1, RB-2, RB-3, RB-4, RB-5, RB-6 (testati via modelli client e `PrintLabClient`)
- **Sessione**: 2

### [ ] Task 10.5 - Test Manuale End-to-End (Checklist)
- **Descrizione**: Eseguire checklist manuale coprendo tutti i Criteri di Accettazione (sezione 5 SPEC.md): 5.1-5.11. Verificare flussi completi: registrazione bobina → stampa multi-materiale → diagnosi LLM → inizializzazione DB (auto e manuale) → filtri → indicatori visivi basso livello.
- **Output**: Documento `TEST_REPORT.md` con risultati
- **RF**: Tutti (RF-1 a RF-16)
- **RB**: Tutte (RB-1 a RB-6)
- **Sessione**: 1

---

## RIEPILOGO TASK PER FASE

| Fase | Task | Sessioni Totali |
|------|------|-----------------|
| 1 - Setup | 3 | 3 |
| 2 - Data Layer | 4 | 4 |
| 3 - Chain of Responsibility | 6 | 6 |
| 4 - Observer | 3 | 3 |
| 5 - Facade + Service | 3 | 3 |
| 6 - Reflection (LLM) | 5 | 5 |
| 7 - REST Controllers | 7 | 7 |
| 8 - Inizializzazione Auto | 1 | 1 |
| 9 - JavaFX UI | 5 | 8 |
| 10 - Testing | 5 | 6 |
| **TOTALE** | **42** | **46** |

---

## ORDINE CONSIGLIATO DI ESECUZIONE

1. **Fase 1** (Setup) → base per tutto
2. **Fase 2** (Entità + Repository) → fondazione data layer
3. **Fase 3** (Chain of Responsibility) → core business logic validazione
4. **Fase 5** (Facade + Service) → orchestrazione servizi backend
5. **Fase 8** (Inizializzazione Auto) → dati di partenza all'avvio
6. **Fase 7** (REST Controllers) → API complete testabili
7. **Fase 6** (Reflection LLM) → feature AI
8. **Fase 9** (JavaFX UI) → interfaccia utente (client REST puro)
9. **Fase 10** (Testing) → validazione finale

---

## NOTE IMPORTANTI PER GLI SVILUPPATORI

1. **Rispettare la distinzione inizializzazione**: Task 1.3 (file JSON), Task 7.2 (`POST /inizializza`, reset completo sempre), Task 8.1 (`DatabaseInitializer`, auto all'avvio solo se DB non esiste o è vuoto) devono mantenere i comportamenti distinti.
2. **Enum distinti**: `EsitoStampa` (9 valori) ≠ `ProblemaComune` (8 valori RF-14) — non confonderli.
3. **Entità StampaFilamento**: Mai rimuoverla, è il ponte per multi-bobina per stampa e statistiche materiale (RB-5).
4. **Codici errore API**: 422 per RB-2, 409 per RB-3, 400 per validazione input, 404 per not found, 500 per LLM non configurato / errore interno.
5. **Observer**: Il pattern Observer lato client è stato rimosso in refactoring dopo il disaccoppiamento REST. La regola RB-4 è gestita da `Rb4Handler` (backend) e da `Filamento.getStatoIndicatore()` / `isSottoSogliaAllarme()` (client).
6. **Architettura client-server**: Lato server tutta la logica di coordinamento passa per `PrintLabFacade`; i controller REST non chiamano direttamente repository/service. Lato client (`app`) i controller JavaFX chiamano `PrintLabClient` + `EsecutoreAsincrono` (nessuna dipendenza da `com.printlab:service`, nessun `PrintLabFacade` iniettato nei controller UI).
7. **LLM Reflection**: Max 3 iterazioni, fallback amichevole sempre gestito (RF-7). Nessuna connessione NVIDIA reale nei test automatizzati.

---

*Documento generato automaticamente in base a SPEC.md, MODELLO_DATI.md, API.md, DESIGN.md, AGENTS.md e codice reale dei moduli `service/` e `app/`*
*Ultimo aggiornamento: 29 dicembre 2026*
