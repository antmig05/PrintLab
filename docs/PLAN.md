# Piano di Sviluppo PrintLab

Questo documento definisce i task di sviluppo per l'applicazione PrintLab (JavaFX + Spring Boot), suddivisi in unità chiudibili in una singola sessione di lavoro. Ogni task elenca i Requisiti Funzionali (RF) e le Regole di Business (RB) implementati/rispettati.

---

## Legenda
- **RF**: Requisito Funzionale (da SPEC.md)
- **RB**: Regola di Business (da SPEC.md)

---

## FASE 1: Setup Progetto e Configurazione

### Task 1.1 - Inizializzazione progetto Spring Boot + JavaFX
- **Descrizione**: Creare struttura progetto Maven/Gradle con dipendenze Spring Boot 3.x, JavaFX, MySQL Driver, JPA/Hibernate, Jackson, validation API
- **File da creare**: `pom.xml` / `build.gradle`, struttura directory `src/main/java`, `src/main/resources`
- **RF**: RF-16 (health check endpoint base)
- **RB**: Nessuna
- **Sessione**: 1

### Task 1.2 - Configurazione database MySQL e application.properties
- **Descrizione**: Configurare `src/main/resources/application.properties` con datasource MySQL, JPA/Hibernate DDL (validate/update), porta server 8080, proprietà NVIDIA API key
- **File da creare/modificare**: `application.properties`, `application-dev.properties` (opzionale)
- **RF**: RF-15, RF-16
- **RB**: Nessuna
- **Sessione**: 1

### Task 1.3 - Creazione file dati iniziali `data/initial-data.json`
- **Descrizione**: Creare file JSON in `src/main/resources/data/initial-data.json` con bobine di esempio (PLA, ABS, PETG, TPU) e stampe di esempio collegate
- **File da creare**: `src/main/resources/data/initial-data.json`
- **RF**: RF-15
- **RB**: Nessuna
- **Sessione**: 1

---

## FASE 2: Entità JPA e Repository (Data Layer)

### Task 2.1 - Entità Filamento (Bobina)
- **Descrizione**: Implementare entità JPA `Filamento` con tutti i campi, enum `Materiale`, validazioni Bean Validation (@NotNull, @Min, @Max), campi calcolati, listener per `ultima_modifica`
- **File da creare**: `com.printlab.model.Filamento`, `com.printlab.model.enums.Materiale`
- **RF**: RF-1, RF-2, RF-8, RF-9, RF-12, RF-13
- **RB**: RB-1, RB-4, RB-6 (campi di supporto)
- **Sessione**: 1

### Task 2.2 - Entità Stampa3D
- **Descrizione**: Implementare entità JPA `Stampa3D` con tutti i campi, enum `EsitoStampa` (9 valori), enum `ProblemaComune` (8 valori RF-14), campo JSON per diagnosi LLM
- **File da creare**: `com.printlab.model.Stampa3D`, `com.printlab.model.enums.EsitoStampa`, `com.printlab.model.enums.ProblemaComune`
- **RF**: RF-3, RF-4, RF-5, RF-6, RF-10, RF-14
- **RB**: Nessuna direttamente (supporta RB-1, RB-2, RB-3 via associazioni)
- **Sessione**: 1

### Task 2.3 - Entità StampaFilamento (Associazione)
- **Descrizione**: Implementare entità JPA `StampaFilamento` con chiavi composte, validazione peso > 0, indici JPA, constraint univoco su (id_stampa, id_filamento)
- **File da creare**: `com.printlab.model.StampaFilamento`
- **RF**: RF-3 (supporto multi-bobina per stampa)
- **RB**: RB-1, RB-2, RB-3, RB-5, RB-6 (dati base per calcoli)
- **Sessione**: 1

### Task 2.4 - Repository JPA
- **Descrizione**: Creare `FilamentoRepository`, `StampaRepository`, `StampaFilamentoRepository` con query custom per filtri (RF-10), statistiche materiale (RB-5), percentuale utilizzo (RB-6)
- **File da creare**: 3 repository in `com.printlab.repository`
- **RF**: RF-2, RF-4, RF-10, RF-11
- **RB**: RB-5, RB-6 (query di aggregazione)
- **Sessione**: 1

---

## FASE 3: Validazione Business Rules - Chain of Responsibility

### Task 3.1 - Infrastructure Chain of Responsibility
- **Descrizione**: Creare classi base `ValidationChain`, `ValidationContext` (DTO), `ValidationException` con codici HTTP (422, 409), handler interface
- **File da creare**: `com.printlab.validation.*` (package chain, handler, exception, context)
- **RF**: RF-3 (validazione salvataggio stampa)
- **RB**: RB-1, RB-2, RB-3, RB-4 (infrastruttura per validazione)
- **Sessione**: 1

### Task 3.2 - Handler RB-2: Controllo peso consumato ≤ residuo disponibile
- **Descrizione**: Implementare `Rb2Handler` che valida per ogni bobina selezionata: `peso_consumato_richiesto <= peso_residuo_attuale`. Se fallisce → lancia `ValidationException` con codice 422
- **File da creare**: `com.printlab.validation.handler.Rb2Handler`
- **RF**: RF-3
- **RB**: **RB-2** (implementazione diretta)
- **Sessione**: 1

### Task 3.3 - Handler RB-3: Controllo somma pesi ≤ peso totale bobine associate
- **Descrizione**: Implementare `Rb3Handler` che valida: `Somma(peso_consumato per stampa) <= Somma(peso_originale bobine associate)`. Se fallisce → lancia `ValidationException` con codice 409
- **File da creare**: `com.printlab.validation.handler.Rb3Handler`
- **RF**: RF-3
- **RB**: **RB-3** (implementazione diretta)
- **Sessione**: 1

### Task 3.4 - Handler RB-1: Aggiornamento automatico peso residuo e consumato totale
- **Descrizione**: Implementare `Rb1Handler` che aggiorna `peso_residuo`, `peso_consumato_totale`, `percentuale_utilizzo` della bobina dopo validazioni. Emette evento per Observer (RB-4)
- **File da creare**: `com.printlab.validation.handler.Rb1Handler`
- **RF**: RF-3
- **RB**: **RB-1** (implementazione diretta), supporta **RB-4** (emette evento)
- **Sessione**: 1

### Task 3.5 - Handler RB-4: Controllo soglia allarme e notifica Observer
- **Descrizione**: Implementare `Rb4Handler` che verifica se `peso_residuo < soglia_allarme` dopo aggiornamento e notifica `ObservationManager` per refresh GUI (indicatori rosso/giallo/verde)
- **File da creare**: `com.printlab.validation.handler.Rb4Handler`
- **RF**: RF-12, RF-13
- **RB**: **RB-4** (implementazione diretta)
- **Sessione**: 1

### Task 3.6 - Assemblaggio catena validazione e integrazione service
- **Descrizione**: Configurare `PrintValidationChain` con ordine: RB-2 → RB-3 → RB-1 → RB-4. Iniettare nel `StampaService` per uso in `salvaStampa()`
- **File da modificare**: `PrintValidationChain`, `StampaService`
- **RF**: RF-3
- **RB**: RB-1, RB-2, RB-3, RB-4 (catena completa)
- **Sessione**: 1

---

## FASE 4: Pattern Observer - Notifiche Livello Basso

### Task 4.1 - Infrastructure Observer
- **Descrizione**: Creare `FilamentoObserver` interface, `FilamentoEvent` (con campo modificato, vecchio/nuovo valore), `ObservationManager` (registry singleton con register/unregister/notify)
- **File da creare**: `com.printlab.observer.*`
- **RF**: RF-12, RF-13
- **RB**: RB-4 (infrastruttura notifica)
- **Sessione**: 1

### Task 4.2 - FilamentoObservable (Subject)
- **Descrizione**: Estendere/avvolgere entità `Filamento` per notificare cambiamenti su `peso_residuo` e `soglia_allarme` tramite `ObservationManager`
- **File da creare**: `com.printlab.model.observable.FilamentoObservable`
- **RF**: RF-12, RF-13
- **RB**: RB-4 (subject che emette eventi)
- **Sessione**: 1

### Task 4.3 - Observer nei Controller UI (S1, S2, S3)
- **Descrizione**: Implementare `FilamentoObserver` in `CtrlS1_Panoramica`, `CtrlS2_Stampe`, `CtrlS3_DettaglioBobine` con logica aggiornamento indicatori visivi: rosso (< soglia), giallo (< 30% originale), verde (ok)
- **File da modificare**: 3 controller in `com.printlab.ui.controller`
- **RF**: RF-12, RF-13
- **RB**: RB-4 (consumo eventi per UI)
- **Sessione**: 1

> **Nota di stato (refactoring)**: La Fase 4 è stata implementata inizialmente (package `com.printlab.app.observer` e controller `CtrlS*` in `com.printlab.ui.controller`) ma è stata poi rimossa in refactoring dopo il disaccoppiamento client-server REST. Le schermate JavaFX ricaricano i dati dal backend via `PrintLabClient` a ogni cambio di vista e dopo ogni scrittura, rendendo ridondanti le notifiche Observer. La regola RB-4 è ora gestita tramite `Rb4Handler` (backend, Chain of Responsibility) e `Filamento.getStatoIndicatore()` (client, calcolo diretto negli indicatori visivi).

---

## FASE 5: Pattern Facade - Interfaccia Unificata

### Task 5.1 - PrintLabFacade (Core)
- **Descrizione**: Implementare `PrintLabFacade` con metodi: `inizializzaDatabase()`, `caricaFilamenti()`, `salvaStampa()`, `eliminaBobina()`, `cercaStampe()`, `getStatoSalute()`, `ottieniConsumoMateriale()`, `ottieniPercentualeFilamento()`
- **File da creare**: `com.printlab.facade.PrintLabFacade`
- **RF**: RF-1, RF-2, RF-3, RF-4, RF-8, RF-9, RF-10, RF-11, RF-15, RF-16
- **RB**: RB-1, RB-2, RB-3, RB-4, RB-5, RB-6 (orchestra tutti)
- **Sessione**: 1

### Task 5.2 - FilamentoService (CRUD + Business)
- **Descrizione**: Implementare service filamenti: CRUD completo, validazione nome univoco, calcolo campi derivati, inizializzazione da JSON, eliminazione con controllo stampe recenti (30 giorni)
- **File da creare**: `com.printlab.service.FilamentoService`
- **RF**: RF-1, RF-2, RF-8, RF-9, RF-15
- **RB**: RB-4 (soglia allarme), RB-6 (percentuale)
- **Sessione**: 1

### Task 5.3 - StampaService (CRUD + Validazione + Filtri)
- **Descrizione**: Implementare service stampe: creazione con `PrintValidationChain`, lettura con filtri RF-10 (nome, esito, materiale, date), dettaglio stampa, consumo totale
- **File da creare**: `com.printlab.service.StampaService`
- **RF**: RF-3, RF-4, RF-10
- **RB**: RB-1, RB-2, RB-3 (tramite chain), RB-5 (dati per statistiche)
- **Sessione**: 1

---

## FASE 6: Pattern Reflection - Diagnosi LLM

### Task 6.1 - DTO e Client NVIDIA LLM
- **Descrizione**: Creare `DiagnosisRequest`, `DiagnosisResponse` DTO, `NvidiaLlmClient` (HTTP client con auth, timeout, retry, gestione errori)
- **File da creare**: `com.printlab.llm.dto.*`, `com.printlab.llm.client.NvidiaLlmClient`
- **RF**: RF-5, RF-6, RF-7, RF-14
- **RB**: Nessuna
- **Sessione**: 1

### Task 6.2 - DiagnosisGenerator (Generatore)
- **Descrizione**: Implementare `DiagnosisGenerator` che costruisce prompt contestuale (stampa + problema + materiale bobine) e chiama `NvidiaLlmClient`
- **File da creare**: `com.printlab.llm.DiagnosisGenerator`
- **RF**: RF-5, RF-6, RF-14
- **RB**: Nessuna
- **Sessione**: 1

### Task 6.3 - DiagnosisValidator (Validatore/Critico)
- **Descrizione**: Implementare `DiagnosisValidator` che verifica: schema JSON completo (tutti i campi richiesti), coerenza parametri vs materiale (es. temperature PLA vs ABS), range valori fisici plausibili
- **File da creare**: `com.printlab.llm.DiagnosisValidator`
- **RF**: RF-5, RF-6, RF-7, RF-14
- **RB**: Nessuna (ma coerenza materiale)
- **Sessione**: 1

### Task 6.4 - DiagnosisReflectionLoop (Ciclo Reflection)
- **Descrizione**: Implementare `DiagnosisReflectionLoop` con max 2-3 iterazioni: Generatore → Validatore → se non valido invia feedback specifico al Generatore → ripeti. Se esaurito/errore → `DiagnosisFallback`
- **File da creare**: `com.printlab.llm.DiagnosisReflectionLoop`, `com.printlab.llm.DiagnosisFallback`
- **RF**: RF-5, RF-6, RF-7 (fallback amichevole)
- **RB**: Nessuna
- **Sessione**: 1

### Task 6.5 - LlmDiagnosisService (Orchestratore)
- **Descrizione**: Implementare `LlmDiagnosisService` che coordina il flusso completo: riceve richiesta, esegue `DiagnosisReflectionLoop`, salva `llm_diagnosis_json` su `Stampa3D`, restituisce risposta strutturata o fallback
- **File da creare**: `com.printlab.llm.LlmDiagnosisService`
- **RF**: RF-5, RF-6, RF-7, RF-14
- **RB**: Nessuna
- **Sessione**: 1

---

## FASE 7: REST Controllers (API Endpoints)

### Task 7.1 - HealthController (GET /health)
- **Descrizione**: Implementare endpoint `GET /health` che restituisce `{stato, record:{bobine, stampe}, llmConfigurato}`. Verifica chiave API NVIDIA configurata
- **File da creare**: `com.printlab.controller.HealthController`
- **RF**: **RF-16** (implementazione diretta)
- **RB**: Nessuna
- **Sessione**: 1

### Task 7.2 - InizializzaController (POST /inizializza) - Inizializzazione MANUALE (bottone)
- **Descrizione**: Implementare endpoint `POST /inizializza` invocato dal pulsante "Inizializza DB" in S1. Comportamento: se il database **NON ESISTE** lo crea, altrimenti **cancella TUTTI i dati** (tutte le tabelle: Filamento, Stampa3D, StampaFilamento) e ricarica da `initial-data.json`. Restituisce `{record:{bobine, stampe}}`. Sempre 200 OK. **Diverso dall'automatico**: SEMPRE fa reset completo.
- **File da creare**: `com.printlab.controller.InizializzaController`
- **RF**: **RF-15** (implementazione diretta, modalità manuale)
- **RB**: Nessuna
- **Sessione**: 1

### Task 7.3 - FilamentoController (CRUD Filamenti)
- **Descrizione**: Implementare `GET/POST/PUT/DELETE /filamenti` e `GET /filamenti/{id}` con validazioni, codici errore 400/404/422, risposta completa con tutti i campi
- **File da creare**: `com.printlab.controller.FilamentoController`
- **RF**: **RF-1, RF-2, RF-8, RF-9** (implementazione diretta)
- **RB**: RB-4 (soglia in risposta), RB-6 (percentuale in risposta)
- **Sessione**: 1

### Task 7.4 - StampaController (CRUD Stampe + Filtri)
- **Descrizione**: Implementare `GET/POST /stampe` e `GET /stampe/{id}`. POST usa `PrintValidationChain` (errori 422 RB-2, 409 RB-3). GET supporta filtri query: nome, esito, materiale, data_inizio, data_fine
- **File da creare**: `com.printlab.controller.StampaController`
- **RF**: **RF-3, RF-4, RF-10** (implementazione diretta)
- **RB**: RB-1, RB-2, RB-3 (tramite chain), RB-5 (dati per statistiche)
- **Sessione**: 1

### Task 7.5 - ConsumoMaterialeController (GET /consumo-materiale)
- **Descrizione**: Implementare endpoint `GET /consumo-materiale` che restituisce array per materiale con `consumo_totale`, `peso_totale_originale`, `residuo_totale` usando query SQL di aggregazione
- **File da creare**: `com.printlab.controller.ConsumoMaterialeController`
- **RF**: RF-11
- **RB**: **RB-5** (implementazione diretta)
- **Sessione**: 1

### Task 7.6 - PercentualeFilamentoController (GET /filamenti/{id}/percentuale)
- **Descrizione**: Implementare endpoint `GET /filamenti/{id}/percentuale` che calcola e restituisce `{id, nome, peso_originale, peso_residuo, peso_consumato, percentuale_utilizzo, calcolo_coerente}`
- **File da creare**: `com.printlab.controller.PercentualeFilamentoController`
- **RF**: RF-11
- **RB**: **RB-6** (implementazione diretta)
- **Sessione**: 1

### Task 7.7 - DiagnosisController (POST /api/diagnosis)
- **Descrizione**: Implementare endpoint `POST /api/diagnosis` che accetta `{id_stampa, problema_comune}`, invoca `LlmDiagnosisService`, restituisce JSON diagnosi o fallback amichevole `{errore: "..."}`
- **File da creare**: `com.printlab.controller.DiagnosisController`
- **RF**: **RF-5, RF-6, RF-7, RF-14** (implementazione diretta)
- **RB**: Nessuna
- **Sessione**: 1

---

## FASE 8: Inizializzazione Automatica all'Avvio

### Task 8.1 - DatabaseInitializer (Component Spring) - Inizializzazione AUTOMATICA all'avvio
- **Descrizione**: Implementare `DatabaseInitializer` (implementa `CommandLineRunner` o `ApplicationRunner`) che **all'avvio del servizio Spring Boot** verifica lo stato del database MySQL:
  - Se il database **NON ESISTE**: Spring Boot/Hibernate crea automaticamente schema e tabelle (tramite `ddl-auto=update/create`), poi `DatabaseInitializer` popola da `initial-data.json` usando `FilamentoService`/`StampaService`
  - Se il database **ESISTE ED È VUOTO** (nessun record in `Filamento`): popola il database da `initial-data.json` (inserisce bobine, stampe, associazioni, calcola pesi residui, consumi totali, percentuali)
  - Se il database **ESISTE E HA DATI**: **NON FA NULLA** - lascia invariato il database esistente (protegge personalizzazioni e lavoro utente)
- **Distinzione chiave**: Questa è l'inizializzazione **automatica all'avvio** (RF-15, Scenario 3.4 Event 1). È DIVERSA dal bottone manuale "Inizializza DB" (Task 7.2) che SEMPRE cancella e ricarica (anche se DB non esiste, lo crea).
- **File da creare**: `com.printlab.config.DatabaseInitializer`
- **RF**: **RF-15** (modalità automatica all'avvio - se DB non esiste o è vuoto)
- **RB**: Nessuna
- **Sessione**: 1

---

### Task 9.1 - Setup JavaFX Application e Main Class
- **Descrizione**: Creare `PrintLabApplication` (extends `Application`), configurazione stage, caricamento FXML principale, integrazione con Spring Boot context
- **File da creare**: `com.printlab.PrintLabApplication`, `module-info.java` (se modulare)
- **RF**: RF-16 (app avviabile)
- **RB**: Nessuna
- **Sessione**: 1

### Task 9.2 - Schermata S1 - Panoramica Generale (Overview)
- **Descrizione**: Implementare `S1_Panoramica.fxml` + `CtrlS1_Panoramica`: pannello sinistro (bobine sintetiche + peso residuo), centro (lista stampe), destra (colonna Diagnosi AI con menu problema RF-14, pulsante genera, output JSON), basso sinistro (pulsante "Inizializza DB"). Observer per indicatori rosso/giallo/verde
- **File da creare**: FXML + Controller in `com.printlab.ui.view.s1`, `com.printlab.ui.controller`
- **RF**: **RF-2, RF-4, RF-5, RF-6, RF-12, RF-13, RF-14, RF-15, RF-16**
- **RB**: RB-4 (indicatori visivi), RB-6 (percentuale in vista)
- **Sessione**: 2

### Task 9.3 - Schermata S2 - Aggiungi Stampa / Visualizza Stampe
- **Descrizione**: Implementare `S2_Stampe.fxml` + `CtrlS2_Stampe`: form superiore (nome, selezione multi-bobina con peso per ciascuna, combo esito 9 valori, salva), centro (tabella stampe con filtri nome/esito/materiale/date, pulsante dettagli). Validazione RB-2 inline. Observer per refresh residui
- **File da creare**: FXML + Controller in `com.printlab.ui.view.s2`, `com.printlab.ui.controller`
- **RF**: **RF-3, RF-4, RF-10**
- **RB**: RB-1, RB-2, RB-3 (validazione form), RB-4 (refresh indicatori)
- **Sessione**: 2

### Task 9.4 - Schermata S3 - Dettaglio Bobine con Filtri
- **Descrizione**: Implementare `S3_DettaglioBobine.fxml` + `CtrlS3_DettaglioBobine`: barra filtri (nome, marca, materiale), tabella centrale (nome, marca, colore, materiale, peso originale, residuo, consumato ultima stampa, azioni modifica/elimina context menu), statistiche rapide. Observer per indicatori. Context menu tasto destro per eliminazione con validazione 30 giorni
- **File da creare**: FXML + Controller in `com.printlab.ui.view.s3`, `com.printlab.ui.controller`
- **RF**: **RF-1, RF-2, RF-8, RF-9, RF-11, RF-12, RF-13**
- **RB**: RB-4 (indicatori), RB-5 (statistiche materiale), RB-6 (percentuale per bobina)
- **Sessione**: 2

### Task 9.5 - Navigazione e Integrazione Facade
- **Descrizione**: Collegare le 3 schermate tramite menu/navigazione, iniettare `PrintLabFacade` in tutti i controller, gestire passaggio dati tra schermate (es. da S3 click bobina → apri S2 per nuova stampa), wiring Observer
- **File da modificare**: Tutti i controller, `PrintLabApplication`
- **RF**: Tutte (integrazione end-to-end)
- **RB**: Tutte (orchestrate via Facade)
- **Sessione**: 1

---

## FASE 10: Testing e Validazione

### Task 10.1 - Test Unitari Spring Boot (Service + Validation + Business Rules) - Eseguiti in `/service`
- **Descrizione**: Scrivere test JUnit 5 per il modulo Spring Boot (`/service`), **tutti SENZA connessione al modello linguistico NVIDIA** (mock obbligatorio):
  - **Service Layer**: `FilamentoService` (CRUD, inizializzazione, calcoli derivati), `StampaService` (salvataggio con catena validazione, filtri RF-10)
  - **Chain of Responsibility**: Ogni handler singolarmente (`Rb2Handler`, `Rb3Handler`, `Rb1Handler`, `Rb4Handler`) e catena completa `PrintValidationChain` con vari scenari (successo, RB-2 fallisce → 422, RB-3 fallisce → 409)
  - **Business Rules (RB1-RB6)**: Test dedicati che verificano ogni regola:
    - RB-1: Peso residuo aggiornato correttamente dopo salvataggio stampa
    - RB-2: Blocco salvataggio se peso_consumato > peso_residuo (errore 422)
    - RB-3: Blocco salvataggio se somma pesi > peso totale bobine (errore 409)
    - RB-4: Attivazione allerta soglia (default 100g) e indicatori rosso/giallo/verde
    - RB-5: Calcolo consumo cumulativo per materiale (query aggregazione)
    - RB-6: Calcolo percentuale utilizzo e campo `calcolo_coerente`
  - **Inizializzazione**: `DatabaseInitializer` (DB vuoto → popola, DB con dati → non fa nulla), `InizializzaController` (sempre reset completo)
  - **Mock LLM**: `NvidiaLlmClient` mockato per tutti i test che coinvolgono diagnosi
  - **Esecuzione**: `cd /service && mvn test`
- **File da creare**: Test in `/service/src/test/java/com.printlab.service`, `com.printlab.validation`, `com.printlab.config`
- **RF**: RF-1, RF-3, RF-5, RF-8, RF-9, RF-15
- **RB**: **RB-1, RB-2, RB-3, RB-4, RB-5, RB-6** (copertura completa)
- **Sessione**: 1

### Task 10.2 - Test Unitari LLM con Mock (Reflection Pattern) - Eseguiti in `/service`
- **Descrizione**: Almeno **un test unitario dedicato** per la funzionalità LLM (`LlmDiagnosisService`, `DiagnosisReflectionLoop`, `DiagnosisGenerator`, `DiagnosisValidator`) che **NON si connette al modello reale NVIDIA**, ma usa una **risposta simulata (mock)**:
  - Mock `NvidiaLlmClient` per restituire JSON di diagnosi predefinito (valido e non valido per testare cicli reflection)
  - Verificare ciclo Generatore → Validatore → Revisione (max 2-3 iterazioni)
  - Verificare fallback amichevole (RF-7) quando validazione fallisce dopo max tentativi
  - Verificare coerenza parametri vs materiale (es. temperature PLA vs ABS nel validatore)
  - Testare `DiagnosisFallback` per messaggio errore localizzato
  - **Esecuzione**: `cd /service && mvn test`
- **File da creare**: Test in `/service/src/test/java/com.printlab.service.llm`
- **RF**: **RF-5, RF-6, RF-7, RF-14** (diagnosi LLM con mock)
- **RB**: Nessuna
- **Sessione**: 1

### Task 10.3 - Test Integrazione API Spring Boot (REST Assured / MockMvc) - Eseguiti in `/service`
- **Descrizione**: Test endpoint REST completi per il modulo Spring Boot, **tutti SENZA connessione al modello linguistico NVIDIA** (mock `NvidiaLlmClient`):
  - `/health` (stato, conteggio record, llmConfigurato)
  - `/inizializza` (modalità manuale, risposta record count)
  - `/filamenti` CRUD (validazioni 400/404/422, campi completi)
  - `/stampe` CRUD + filtri (nome, esito, materiale, date) + validazione catena (422 RB-2, 409 RB-3)
  - `/consumo-materiale` (RB-5 aggregazione per materiale)
  - `/filamenti/{id}/percentuale` (RB-6 calcolo + `calcolo_coerente`)
  - `/api/diagnosis` (successo con mock LLM, fallback, errori)
  - **Esecuzione**: `cd /service && mvn test`
- **File da creare**: Test in `/service/src/test/java/com.printlab.controller`
- **RF**: RF-3, RF-4, RF-5, RF-6, RF-7, RF-10, RF-11, RF-14, RF-15, RF-16
- **RB**: RB-1, RB-2, RB-3, RB-4, RB-5, RB-6
- **Sessione**: 1

### Task 10.4 - Test Unitari JavaFX (UI Controllers + Client Facade) - Eseguiti in `/app`
- **Descrizione**: Scrivere test JUnit 5 + TestFX per il modulo JavaFX (`/app`), **diversi dai test Spring Boot**, **tutti SENZA connessione al modello linguistico NVIDIA** (mock `PrintLabClient`):
  - **Controller UI**: `S1Controller`, `S2Controller`, `S3Controller` - test interazioni utente (click, input, navigazione)
  - **Client Facade**: `PrintLabClient` - test metodi `getFilamenti()`, `creaStampa()`, `eliminaFilamento()`, `cercaStampe()`, `generaDiagnosi()` con mock del backend
  - **Indicatori visivi (RB-4)**: Verificare che il calcolo dello stato indicatore su `Filamento.getStatoIndicatore()` restituisca correttamente `ROSSO` (< soglia), `GIALLO` (< 30% originale), `VERDE` (ok)
  - **Validazione UI**: Test validazione inline RB-2 nel form S2 (messaggio errore se peso > residuo)
  - **Navigazione**: Test passaggio dati tra schermate (es. S3 click bobina → apre S2 per nuova stampa)
  - **Inizializzazione DB bottone**: Test click "Inizializza DB" in S1 invoca endpoint e mostra messaggio conferma
  - **Diagnosi AI colonna S1**: Test selezione problema RF-14, click "Genera diagnosi", visualizzazione JSON (con **mock LLM** che restituisce risposta simulata)
  - **Esecuzione**: `cd /app && mvn test`
- **File da creare**: Test in `/app/src/test/java/com.printlab.app`
- **RF**: RF-1, RF-2, RF-3, RF-4, RF-5, RF-6, RF-8, RF-9, RF-10, RF-11, RF-12, RF-13, RF-14, RF-15, RF-16
- **RB**: RB-1, RB-2, RB-3, RB-4, RB-5, RB-6 (testati via UI/Client Facade)
- **Sessione**: 2

### Task 10.5 - Test Manuale End-to-End (Checklist)
- **Descrizione**: Eseguire checklist manuale coprendo tutti i Criteri di Accettazione (sezione 5 SPEC.md): 5.1-5.11. Verificare flussi completi: registrazione bobina → stampa multi-materiale → diagnosi LLM → inizializzazione DB (auto e manuale) → filtri → notifiche basso livello → indicatori visivi
- **Output**: Documento `TEST_REPORT.md` con risultati
- **RF**: Tutti (RF-1 a RF-16)
- **RB**: Tutte (RB-1 a RB-6)
- **Sessione**: 1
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
4. **Fase 5** (Facade + Service) → orchestrazione servizi
5. **Fase 8** (Inizializzazione Auto) → dati di partenza
6. **Fase 7** (REST Controllers) → API complete testabili
7. **Fase 4** (Observer) → notifiche tempo reale
8. **Fase 6** (Reflection LLM) → feature AI
9. **Fase 9** (JavaFX UI) → interfaccia utente
10. **Fase 10** (Testing) → validazione finale

---

## NOTE IMPORTANTI PER GLI SVILUPPATORI

1. **Rispettare la distinzione inizializzazione**: Task 1.3 (file JSON), Task 7.2 (POST manuale), Task 8.1 (auto all'avvio) devono mantenere i comportamenti distinti
2. **Enum distinti**: `EsitoStampa` (9 valori) ≠ `ProblemaComune` (8 valori RF-14) — non confonderli
3. **Entità StampaFilamento**: Mai rimuoverla, è il ponte per multi-bobina per stampa e statistiche materiale (RB-5)
4. **Codici errore API**: 422 per RB-2, 409 per RB-3, 400 per validazione input, 404 per not found
5. **Observer**: Il pattern Observer lato client è stato rimosso in refactoring dopo il disaccoppiamento REST. La regola RB-4 è gestita da `Rb4Handler` (backend) e da `Filamento.getStatoIndicatore()` / `isSottoSogliaAllarme()` (client).
6. **Facade**: Tutta la logica di coordinamento passa per `PrintLabFacade` — i controller UI non chiamano direttamente repository/service
7. **LLM Reflection**: Max 2-3 iterazioni, fallback amichevole sempre gestito (RF-7)

---

*Documento generato automaticamente in base a SPEC.md, MODELLO_DATI.md, API.md, DESIGN.md, AGENTS.md*
*Ultimo aggiornamento: 18 dicembre 2026*