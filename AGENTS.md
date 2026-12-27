# AGENTS.md: Contexto e Istruzioni per Agenti su PrintLab

## Panoramica Progetto

Questo progetto consiste nella costruzione di un'applicazione **JavaFX** con un backend **Spring Boot** per la gestione di bobine di filamento per stampa 3D e il tracciamento delle stampe. L'applicazione funziona con un database **MySQL locale** e un singolo utente, senza funzionalità di autenticazione o ruoli multipli.

## Stato Attuale

- **Data di creazione**: 17 dicembre 2026
- **Ultimo aggiornamento**: 27 dicembre 2026 (Fase 9 completata, disaccoppiamento client-server e fix funzionali E2E completati; prossima fase: Fase 10 - Testing)
- **Progetto**: 3D Printing Filament & Print Management Application
- **File principali**:
  - `docs/SPEC.md` - Specifiche complete del progetto (246 righe)
  - `docs/MODELLO_DATI.md` - Modello dati completo (soddisfa RF1-RF16 e RB1-RB6)
  - `docs/API.md` - Documentazione completa endpoint REST (587 righe, 8 sezioni)
  - `docs/DESIGN.md` - Design patterns architetturali (Chain of Responsibility, Observer lato client, Facade, Reflection)
  - `docs/PLAN.md` - Piano di sviluppo (42 task, 10 fasi, 46 sessioni — da rinominare in `docs/PIANO.md` per la consegna)
  - `AGENTS.md` - Questo file di contesto per gli agenti
- **Fase 1 (Setup) completata**: Task 1.1, 1.2, 1.3 chiusi
- **Fase 2 (Data Layer) completata**: Task 2.1, 2.2, 2.3, 2.4 chiusi
- **Fase 3 (Chain of Responsibility) completata**: Task 3.1, 3.2, 3.3, 3.4, 3.5, 3.6 chiusi
- **Fase 4 (Observer) completata**: spostato lato client (`com.printlab.app.observer` + `com.printlab.ui.controller`) dopo il disaccoppiamento `app` ↔ `service`
- **Fase 5 (Facade + Service) completata**: Task 5.1 (`PrintLabFacade`), Task 5.2 (`FilamentoService`), Task 5.3 (`StampaService`) chiusi
- **Fase 6 (Reflection LLM) completata**: Task 6.1–6.5 chiusi (`NvidiaLlmClient` con `llm.api-key`, thinking disabilitato, timeout HTTP 10s/30s; `DiagnosisResponse` con `@SerializedName` + `@JsonProperty`)
- **Fase 7 (REST Controllers) completata**: Task 7.1–7.7 chiusi
  - Task 7.1: `HealthController` → `GET /health` (`{"stato":"ok","record":{"bobine":...,"stampe":...,"associazioni":...},"llmConfigurato":...}`)
  - Task 7.2: `InizializzaController` → `POST /inizializza` (`{"record":{"bobine":...,"stampe":...,"associazioni":...}}`)
  - Task 7.3: `FilamentoController` → `GET/POST/PUT/DELETE /filamenti` + `GET /filamenti/{id}`
  - Task 7.4: `StampaController` → `GET/POST /stampe` + `GET /stampe/{id}`
  - Task 7.5: `ConsumoMaterialeController` → `GET /consumo-materiale`
  - Task 7.6: `PercentualeFilamentoController` → `GET /filamenti/{id}/percentuale`
  - Task 7.7: `DiagnosisController` → `POST /api/diagnosis`
- **Fase 8 (Inizializzazione Auto) completata**: Task 8.1 chiuso (`DatabaseInitializer` → `CommandLineRunner` all'avvio)
- **Fase 9 (Interfaccia JavaFX) completata**: Task 9.1–9.5 chiusi
  - Shell layout con top bar e navbar fissa (`App.java`), tema scuro AtlantaFX `PrimerDark` + `styles.css`
  - Schermate `s1.fxml`/`S1Controller`, `s2.fxml`/`S2Controller`, `s3.fxml`/`S3Controller` (creazione, modifica, filtri live, eliminazione con pulsante e context menu dedicato per riga)
  - Comunicazione client-server REST pura e asincrona via `PrintLabClient` + `EsecutoreAsincrono` (`Task` JavaFX)
  - Disaccoppiamento completo: rimossa la dipendenza Maven `com.printlab:service` da `app/pom.xml`, creati modelli/enum/observer client-side in `com.printlab.app.*`
- **Prossima fase**: **Fase 10 - Testing (`mvn test` in `service/` e `app/` senza LLM reale)** + finalizzazione documenti di consegna (`README.md`, `docs/PIANO.md`, `docs/RELAZIONE.md`, presentazione pitch, provenienza dati)

## Modello Dati (MODELLO_DATI.md)

Il modello dati è stato creato in `docs/MODELLO_DATI.md` e include:

### Entità Principali (3 entità collegate da relazioni):

1. **Filamento** (Bobina di filamento)
   - Campi: id, nome, marca, colore, materiale, peso_originale, peso_residuo, peso_consumato_totale, percentuale_utilizzo, soglia_allarme, data_creazione, ultima_modifica
   - Relazione: Uno-a-molti con StampaFilamento

2. **Stampa3D** (Stampa 3D)
   - Campi: id, nome, esito, descrizione, data_creazione, problema_comune, llm_diagnosis_json, consumo_totale_filamento
   - Enum esito (9 valori): Successo, Fallimento, Ritiro, Warping, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle
   - Enum problema_comune (8 valori RF-14): Warping, Stringing, Ritiro, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle

3. **StampaFilamento** (Associazione molti-a-molti)
   - Campi: id, id_stampa (FK), id_filamento (FK), peso_consumato, data_assegnazione
   - **Questa entità realizza la relazione uno-a-many richiesta**: Filamento → StampaFilamento → Stampa3D
   - Consente a una stampa di utilizzare più bobine contemporaneamente e a una bobina di essere usata in più stampe

### Vincoli e Regole di Business:

- **RB-1**: Calcolo automatico peso_residuo al registrazione stampa
- **RB-2**: Impedimento consumo eccedente il residuo disponibile
- **RB-3**: Verifica somma pesi consumati ≤ peso totale bobine associate
- **RB-4**: Allarme basso livello filamento (soglia default 100g)
- **RB-5**: Tracciamento consumo cumulativo per tipo di materiale
- **RB-6**: Calcolo percentuale utilizzo per bobina

### Comportamento Inizializzazione (come specificato in MODELLO_DATI.md):

- **Avvio automatico (AUTOMATICO all'avvio del servizio Spring Boot)**: Il sistema verifica lo stato del database MySQL all'avvio:
  - Se il database **NON ESISTE**: lo crea (schema + tabelle) e lo popola da `data/initial-data.json`
  - Se il database **ESISTE ED È VUOTO** (nessun record in `Filamento`): lo popola da `data/initial-data.json`
  - Se il database **ESISTE E HA DATI**: **lasciato invariato** (protegge personalizzazioni utente)
- **Bottone manuale "Inizializza DB" (MANUALE)**: Cancella tutti i dati e ricarica dal file JSON (permette reset completo). Se il database non esiste viene creato.
- Questa distinzione riflette le specifiche RF-15 e Scenario 3.4 del SPEC

### Documentazione API (API.md)

Il file `docs/API.md` contiene la documentazione completa di tutti gli endpoint REST (587 righe, 8 sezioni):

1. **Endpoint di Salute** - `GET /health` (RF-16): stato servizio, conteggio record, verifica configurazione LLM NVIDIA
2. **Inizializzazione Database** - `POST /inizializza` (RF-15): popola/re-popola DB da `data/initial-data.json`, con distinzione avvio automatico vs bottone manuale
3. **Diagnosi LLM** - `POST /api/diagnosis` (RF-6): accetta id_stampa + problema_comune, chiama LLM NVIDIA, restituisce JSON strutturato o errore amichevole (RF-7)
4. **Gestione Filamenti (CRUD)** - `GET/POST/PUT/DELETE /filamenti` e `GET /filamenti/{id}`: creazione, lettura, aggiornamento, eliminazione bobine con validazioni
5. **Gestione Stampe 3D (CRUD)** - `GET/POST /stampe` e `GET /stampe/{id}`: registrazione stampe con associazione multi-bobina, filtri opzionali (nome, esito, materiale, date)
6. **Regole Business RB-5** - `GET /consumo-materiale`: consumo cumulativo raggruppato per materiale con query SQL equivalente
7. **Regole Business RB-6** - `GET /filamenti/{id}/percentuale`: calcolo percentuale utilizzo + campo `calcolo_coerente` per verificare coerenza dati
8. **Riepilogo Codici Errore** - Tabella completa: 200, 400, 404, 409 (RB-3), 422 (RB-2), 500
9. **Esempi Completi** - Flussi curl per registrazione stampa, inizializzazione DB, gestione errori

Formati risposta chiave:
- `/health` → `{"stato": "ok", "record": {"bobine": ..., "stampe": ..., "associazioni": ...}, "llmConfigurato": true|false}`
- `/inizializza` → `{"record": {"bobine": ..., "stampe": ..., "associazioni": ...}}`
- `/api/diagnosis` → JSON diagnosi (campi `snake_case`) o `{"errore": "messaggio amichevole"}`
- `/consumo-materiale` → Array per materiale con consumo_totale, peso_totale_originale, residuo_totale
- `/filamenti/{id}/percentuale` → `{id, nome, peso_originale, peso_residuo, peso_consumato, percentuale_utilizzo, calcolo_coerente}`

### Design Patterns Architetturali (DESIGN.md)

Il file `docs/DESIGN.md` documenta 4 pattern principali adottati per risolvere problemi architetturali specifici:

1. **Chain of Responsibility** - Validazione regole business RB-1→RB-6 prima salvataggio stampa
   - Handler sequenziali: RB-2 (peso ≤ residuo) → RB-3 (somma ≤ totale) → RB-1 (aggiorna residuo) → RB-4 (allarme soglia)
   - Restituisce errori specifici: 422 (RB-2), 409 (RB-3)
   - Package `com.printlab.validation`: `ValidationHandler`, `ValidationChain`, `PrintValidationChain`, `ValidationContext`, `ValidationException` + handler `Rb1Handler`, `Rb2Handler`, `Rb3Handler`, `Rb4Handler`
   - `Rb4Handler` registra in `ValidationContext` gli id dei filamenti scesi sotto soglia di allarme

2. **Observer (Lato Client)** - Allerta livello basso filamento con refresh GUI
   - Vive esclusivamente nel modulo `app` (`com.printlab.app.observer` e `com.printlab.ui.controller`), disaccoppiato dal backend Spring Boot
   - `ObservationManager` (singleton thread-safe client-side) registra osservatori globali e per-filamento, notifica tutti gli interessati
   - `FilamentoObserver` (interfaccia funzionale) implementato da `CtrlS1_Panoramica` (globale), `CtrlS2_Stampe` (globale) e `CtrlS3_DettaglioBobine` (per-filamento)
   - `FilamentoEvent` trasporta id filamento, nome, campo modificato, vecchio/nuovo valore, `TipoModifica` (`PESO_RESIDUO` o `SOGLIA_ALLARME`), timestamp
   - Indicatori visivi (`StatoIndicatore`): `ROSSO` (< soglia), `GIALLO` (< 30% originale), `VERDE` (ok)

3. **Facade** - Interfaccia unica per 3 UI JavaFX (S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine)
   - Lato client (`app`): `PrintLabClient` funge da Client Facade HTTP/Gson (unico punto in cui è definito `INDIRIZZO_SERVIZIO`), invocato in modo asincrono tramite `EsecutoreAsincrono`
   - Lato server (`service`): `PrintLabFacade` nasconde la complessità backend (inizializzazione, caricamento dati, salvataggio con validazione, filtraggio, health check, consumo materiale, percentuale filamento) delegando a `FilamentoService` e `StampaService`

### `FilamentoService` (Task 5.2 - Fase 5)

Package `com.printlab.service`, annotato `@Service` + `@Transactional`. Espone:

- `trovaTutti()` - lista tutte le bobine (`readOnly = true`)
- `trovaPerId(Long id)` - recupera una bobina per id (`readOnly = true`)
- `salva(Filamento)` - crea o aggiorna bobina con validazione nome univoco (RF-1, RF-8), soglia allarme default 100g (RB-4)
- `aggiorna(Long id, Filamento)` - aggiorna campi di una bobina esistente
- `elimina(Long id)` - elimina se non usata in stampe degli ultimi 30 giorni, altrimenti restituisce `false`
- `inizializzaDaJson(List<Map>)` - carica filamenti da `initial-data.json`
- `calcolaPercentualeUtilizzo(Filamento)` - ricalcola percentuale (RB-6)
- `isSottoSogliaAllarme(Filamento)` - verifica RB-4

Query aggiunte a `StampaFilamentoRepository`:
- `countAssociazioniRecenti(Long idFilamento, LocalDateTime dataLimite)` - conta associazioni con stampe recenti (SQL nativo `SELECT COUNT(*)`, per blocco eliminazione 30 giorni)
- `deleteByIdFilamento(Long idFilamento)` - rimuove associazioni storiche (> 30 giorni) prima della cancellazione del filamento per rispettare il vincolo FK MySQL

4. **Reflection (Agentic)** - Validazione e revisione diagnosi LLM su `POST /api/diagnosis`
   - Ciclo Generatore (LLM NVIDIA) → Validatore/Critico (schema JSON + coerenza materiale) → Revisione mirata → Salvataggio o fallback amichevole
   - Garantisce output strutturato valido e parametri coerenti col materiale (es. temperature PLA vs ABS)

### Endpoint API Importanti:
- **GET /health** (RF-16): `{"stato": "ok", "record": {"bobine", "stampe", "associazioni"}, "llmConfigurato"}`
- **POST /inizializza** (RF-15): Popola/re-popola database da file JSON → `{"record": {"bobine", "stampe", "associazioni"}}`
- **POST /api/diagnosis** (RF-6): Diagnosi LLM NVIDIA → JSON strutturato (`snake_case`) o errore amichevole
- **GET /stampe** (RF-10): Con filtri opzionali (nome, esito, materiale, data_inizio, data_fine)
- **POST /stampe** (RF-3): Validazione RB-2 (422) e RB-3 (409)
- **GET /consumo-materiale** (RB-5): Consumo cumulativo per materiale
- **GET /filamenti/{id}/percentuale** (RB-6): Percentuale utilizzo bobina + `calcolo_coerente`

### Piano di Sviluppo (PLAN.md)

Il file `docs/PLAN.md` contiene il piano di sviluppo completo con **42 task** suddivisi in **10 fasi** per **46 sessioni** di lavoro:

**Fasi principali:**
1. **Setup** (3 task) - Progetto Spring Boot + JavaFX, MySQL, JSON dati iniziali
2. **Data Layer** (4 task) - Entità JPA (Filamento, Stampa3D, StampaFilamento) + Repository
3. **Chain of Responsibility** (6 task) - Validazione RB-1→RB-6 con handler sequenziali
4. **Observer** (3 task) - Notifiche livello basso filamento (3 controller UI)
   - Task 4.1: Infrastructure Observer (`FilamentoObserver`, `FilamentoEvent`, `ObservationManager`)
   - Task 4.2: `FilamentoObservable` (Subject wrapper attorno a `Filamento`)
   - Task 4.3: Controller UI S1, S2, S3 che implementano `FilamentoObserver`
5. **Facade + Service** (3 task) - PrintLabFacade, FilamentoService, StampaService
6. **Reflection LLM** (5 task) - Ciclo Generatore→Validatore→Revisione per diagnosi
7. **REST Controllers** (7 task) - 7 endpoint API completi ✅ completata
8. **Inizializzazione Auto** (1 task) - DatabaseInitializer all'avvio (prossima)
9. **JavaFX UI** (5 task) - S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine, Navigazione
10. **Testing** (5 task) - **Test SENZA connessione LLM NVIDIA** (mock obbligatorio)

**Requisiti Testing (FASE 10):**
- **Task 10.1-10.3** (modulo `/service`): Unit test Spring Boot (Service, Validation, RB1-RB6, API integration) - `cd /service && mvn test`
- **Task 10.2** dedicato: Test LLM Reflection Pattern con **mock NvidiaLlmClient** (risposta simulata, no connessione reale)
- **Task 10.4** (modulo `/app`): Unit test JavaFX + TestFX (UI Controllers, Facade, Observer, mock LLM) - `cd /app && mvn test`
- **Task 10.5**: Test manuale E2E checklist criteri accettazione SPEC.md 5.1-5.11

### Scelte di Implementazione (Fase 2 - Data Layer)

Le entità JPA e i repository sono stati implementati in **Java puro senza Lombok**:
- Ogni entità ha costruttore default, costruttore con tutti gli argomenti, getter/setter espliciti, `equals()`, `hashCode()` e `toString()` scritti a mano
- **Nessuna dipendenza Lombok** nel `pom.xml` (rimossa)
- I tipi numerici per i pesi usano `BigDecimal` (non `int` né `double`) per evitare errori di arrotondamento su calcoli decimali (percentuale utilizzo, consumo cumulato) e per mappare correttamente le colonne `DECIMAL` di MySQL
- I repository estendono solo `JpaRepository` (rimosso `JpaSpecificationExecutor`, non necessario per le query attuali)
- Le query di aggregazione per RB-5 usano **SQL nativo** (`@Query(nativeQuery = true)`) sui nomi delle tabelle reali (`filamenti`, `stampe_filamento`)
- Enums nel package `com.printlab.model.enums`: `EsitoStampa.java`, `Materiale.java`, `ProblemaComune.java`
- `FilamentoListener` in `com.printlab.model.listener` per callback JPA sull'entità `Filamento`

### Scelte di Implementazione (Fase 6 - Reflection LLM)

- **Gson invece di Jackson**: Per la conversione JSON si usa **Google Gson** (`com.google.code.gson:gson:2.10.1`), non Jackson. I file che usano `ObjectMapper`/`JsonNode` sono stati migrati su `Gson`/`JsonParser`/`JsonObject`:
  - `PrintLabFacade.java` (lettura `initial-data.json`)
  - `NvidiaLlmClient.java` (serializzazione richiesta e parsing risposta API NVIDIA)
  - `DiagnosisValidator.java` (parsing e validazione risposta JSON diagnosi)
  - `DiagnosisFallback.java` (risposta amichevole quando validazione fallisce)
  - `DiagnosisReflectionLoop.java` (ciclo Generatore → Validatore → revisione, max 3 iterazioni)
  - `LlmDiagnosisService.java` (orchestratore: esegue loop, salva `llm_diagnosis_json` su `Stampa3D`, restituisce risposta o fallback)
  - Nessuna dipendenza Lombok
- I tipi numerici per i pesi usano `BigDecimal`
- `DiagnosisResponse` e `ParametriRaccomandati` usano sia `@SerializedName` (Gson) sia `@JsonProperty` (Jackson) per mappare coerentemente i campi JSON `snake_case` (es. `cause_possibili`, `temperatura_ugello`) sia in deserializzazione LLM sia in output REST
- `NvidiaLlmClient` disabilita il thinking del modello (`"chat_template_kwargs": {"enable_thinking": false}`) e imposta timeout espliciti su `RestTemplate` (`SimpleClientHttpRequestFactory`: connect 10s, read 30s)

## Linee Guida per gli Agenti

### Quando si lavora su questo progetto:

1. **Rispettare il modello dati**: Tutte le modifiche al database schema o alle entità Java devono allinearsi con `docs/MODELLO_DATI.md`

2. **Mantenere le due modalità di inizializzazione**: Qualsiasi modifica al codice di inizializzazione deve preservare la distinzione tra:
   - Inizializzazione all'avvio (solo se DB vuoto o non esiste)
   - Bottone manuale (sempre cancella e ricarica)

3. **Validazione business rules**: Tutte le regole RB1-RB6 devono essere implementate nel backend Spring Boot:
   - Controllo disponibilità filamento prima del salvataggio stampa
   - Aggiornamento automatico peso residuo bobina
   - Allarme livello basso filamento
   - Ecc.

4. **Endpoint API consistency**: Gli endpoint devono restituire i formati specificati:
   - `/health` → `{"stato": "ok", "record": {"bobine", "stampe", "associazioni"}, "llmConfigurato"}`
   - `/inizializza` → `{"record": {"bobine", "stampe", "associazioni"}}`
   - `/api/diagnosis` → JSON strutturato (`snake_case`) o messaggio errore amichevole

5. **Mantenere la relazione entità**: L'entità `StampaFilamento` deve rimanere come ponte tra `Filamento` e `Stampa3D` per supportare:
   - Stampe con più materiali/bobine contemporaneamente
   - Tracciamento peso consumato per ciascuna combinazione
   - Calcolo statistiche per materiale (RB-5)

6. **Testing senza LLM reale**: Tutti i test automatizzati (unit + integration) in **entrambi i moduli** (`service/` e `app/`) devono usare **mock per NvidiaLlmClient** (e nessun backend reale in `app/`) - nessuna connessione al modello NVIDIA reale durante i test.

7. **Proprietà LLM (configurazione esterna)**:
   - I nomi delle proprietà **devono essere esattamente**: `llm.base-url`, `llm.model` (in `service/src/main/resources/application.properties`) e **`llm.api-key`** (SOLO nel file esterno `service/config/application.properties`).
   - La cartella `/service/config/` è esclusa da Git tramite `.gitignore` (non versionare mai la chiave API).
   - Il database MySQL locale in `service/src/main/resources/application.properties` punta a `127.0.0.1:3306/<matricola>` con `root`/`root`.

8. **Observer Pattern (Lato Client)**:
   - Le classi Observer (`FilamentoEvent`, `FilamentoObserver`, `ObservationManager`) vivono esclusivamente nel modulo `app` (`com.printlab.app.observer`).
   - S1 e S2 (`CtrlS1_Panoramica`, `CtrlS2_Stampe`) sono osservatori **globali**; S3 (`CtrlS3_DettaglioBobine`) è osservatore **per-filamento**.
   - Se S1/S2 è già globale, **non** deve registrarsi anche per ogni singolo filamento (eviterebbe doppie notifiche).

9. **Disaccoppiamento client-server (`app` ↔ `service`)**:
   - `app/pom.xml` **non** deve avere alcuna dipendenza da `com.printlab:service`: i due progetti Maven devono compilare ed eseguirsi indipendentemente (`cd service && mvn spring-boot:run`, `cd app && mvn javafx:run`).
   - `app` usa i propri DTO/enum client-side in `com.printlab.app.model` e comunica col backend solo via HTTP/JSON tramite `PrintLabClient` + `EsecutoreAsincrono`.

### Struttura File Importante:

```
PrintLab/
├── docs/
│   ├── SPEC.md          # Specifiche complete (non modificare)
│   ├── MODELLO_DATI.md  # Modello dati (soddisfa RF1-RF16, RB1-RB6)
│   ├── API.md           # Documentazione completa endpoint REST
│   ├── DESIGN.md        # Design patterns architetturali (aggiornato)
│   └── PLAN.md          # Piano di sviluppo (da rinominare in PIANO.md per consegna)
├── AGENTS.md            # Questo contesto per agenti
├── README.md            # Istruzioni avvio/test (da compilare per consegna)
├── service/             # Modulo Spring Boot (backend, progetto Maven indipendente)
│   ├── config/
│   │   └── application.properties  # configurazione esterna (solo llm.api-key) - IGNORATO da git
│   └── src/main/java/com/printlab/
│       ├── controller/                    # Fase 7 - REST Controllers
│       │   ├── HealthController.java          # Task 7.1 - GET /health
│       │   ├── InizializzaController.java     # Task 7.2 - POST /inizializza
│       │   ├── FilamentoController.java       # Task 7.3 - CRUD /filamenti
│       │   ├── StampaController.java          # Task 7.4 - CRUD /stampe
│       │   ├── ConsumoMaterialeController.java # Task 7.5 - GET /consumo-materiale
│       │   ├── PercentualeFilamentoController # Task 7.6 - GET /filamenti/{id}/percentuale
│       │   └── DiagnosisController.java       # Task 7.7 - POST /api/diagnosis
│       ├── controller/dto/
│       │   ├── DiagnosisApiRequest.java       # DTO richiesta diagnosi (id_stampa, problema_comune)
│       │   └── StampaCreazioneRequest.java    # DTO creazione stampa con consumi filamento
│       ├── facade/
│       │   └── PrintLabFacade.java            # Task 5.1 - Backend Facade unificato (Gson + llm.api-key)
│       ├── llm/
│       │   ├── dto/
│       │   │   ├── DiagnosisRequest.java   # Task 6.1 - DTO input diagnosi
│       │   │   └── DiagnosisResponse.java  # Task 6.1 - DTO output diagnosi (@SerializedName + @JsonProperty)
│       │   ├── client/
│       │   │   ├── LlmClientException.java # Task 6.1 - eccezione dominio errori NVIDIA
│       │   │   └── NvidiaLlmClient.java    # Task 6.1 - client HTTP Gson + RestTemplate (timeout + no-thinking)
│       │   ├── DiagnosisGenerator.java     # Task 6.2 - costruisce prompt e chiama NvidiaLlmClient
│       │   ├── DiagnosisValidator.java     # Task 6.3 - validatore/critico diagnosi LLM (schema + coerenza materiale)
│       │   ├── DiagnosisFallback.java      # Task 6.4 - risposta fallback amichevole (RF-7)
│       │   ├── DiagnosisReflectionLoop.java # Task 6.4 - ciclo Generatore → Validatore → revisione (max 3 iterazioni)
│       │   └── LlmDiagnosisService.java    # Task 6.5 - orchestratore flusso diagnosi + salvataggio JSON su Stampa3D
│       ├── model/
│       │   ├── Filamento.java
│       │   ├── Stampa3D.java
│       │   ├── StampaFilamento.java
│       │   ├── enums/
│       │   │   ├── EsitoStampa.java        # enum esito stampa (9 valori)
│       │   │   ├── Materiale.java          # enum materiale filamento (PLA, ABS, PETG, TPU, PVA, Altro)
│       │   │   └── ProblemaComune.java     # enum problema comune (8 valori RF-14)
│       │   └── listener/
│       │       └── FilamentoListener.java  # callback JPA entità Filamento
│       ├── repository/
│       │   ├── FilamentoRepository.java
│       │   ├── StampaFilamentoRepository.java
│       │   ├── StampaRepository.java
│       │   └── dto/ConsumoMaterialeDto.java   # DTO output GET /consumo-materiale
│       ├── service/
│       │   ├── FilamentoService.java          # Task 5.2 - CRUD filamenti + business rules + deleteByIdFilamento
│       │   ├── StampaService.java             # Task 5.3 - CRUD stampe, filtri RF-10, consumo totale
│       │   ├── DatabaseInitializer.java       # Task 8.1 - inizializzazione DB all'avvio (CommandLineRunner)
│       │   └── ServiceApplication.java        # classe main Spring Boot
│       └── validation/
│           ├── chain/
│           │   ├── ValidationChain.java
│           │   └── PrintValidationChain.java  # catena handler RB-2 → RB-3 → RB-1 → RB-4
│           ├── context/
│           │   └── ValidationContext.java     # contesto validazione (FilamentoConsumo + allarmi RB-4)
│           ├── exception/
│           │   └── ValidationException.java   # eccezione validazione con codice regola + HTTP status
│           └── handler/
│               ├── ValidationHandler.java
│               ├── Rb1Handler.java
│               ├── Rb2Handler.java
│               ├── Rb3Handler.java
│               └── Rb4Handler.java            # rileva bobine sotto soglia e le registra in ValidationContext
│   └── src/main/resources/
│       ├── application.properties             # datasource MySQL (127.0.0.1/<matricola>) + llm.base-url + llm.model
│       └── data/
│           └── initial-data.json              # 50 record di esempio (13 filamenti, 12 stampe, 25 associazioni)
├── app/                 # Modulo JavaFX (frontend, progetto Maven indipendente)
│   └── src/main/java/com/printlab/
│       ├── app/
│       │   ├── App.java                         # Shell layout JavaFX + tema PrimerDark + top bar/navbar fissa
│       │   ├── EsecutoreAsincrono.java          # Esecuzione asincrona chiamate REST via Task JavaFX
│       │   ├── PrintLabClient.java              # Client Facade HTTP/Gson (unico punto INDIRIZZO_SERVIZIO)
│       │   ├── ServizioException.java           # Eccezione HTTP checked per errori backend
│       │   ├── S1Controller.java                # Schermata S1 - Panoramica + Diagnosi AI
│       │   ├── S2Controller.java                # Schermata S2 - Registra/Visualizza Stampe (tabella editabile)
│       │   ├── S3Controller.java                # Schermata S3 - Filtri, Creazione, Modifica, Eliminazione Bobine
│       │   ├── model/
│       │   │   ├── Filamento.java               # DTO client-side (senza JPA)
│       │   │   ├── Stampa3D.java                # DTO client-side (senza JPA)
│       │   │   └── enums/
│       │   │       ├── EsitoStampa.java
│       │   │       ├── Materiale.java
│       │   │       └── ProblemaComune.java
│       │   └── observer/
│       │       ├── FilamentoEvent.java          # Evento client-side
│       │       ├── FilamentoObserver.java       # Interfaccia funzionale Observer client-side
│       │       └── ObservationManager.java      # Registry singleton thread-safe client-side
│       └── ui/controller/
│           ├── StatoIndicatore.java             # Enum ROSSO/GIALLO/VERDE
│           ├── CtrlS1_Panoramica.java           # Osservatore globale S1
│           ├── CtrlS2_Stampe.java               # Osservatore globale S2
│           └── CtrlS3_DettaglioBobine.java      # Osservatore per-filamento S3
│   └── src/main/resources/com/printlab/app/
│       ├── s1.fxml
│       ├── s2.fxml
│       ├── s3.fxml
│       └── styles.css
└── ...                  # Altri file progetto
```

### Segnali di Attenzione (Cosa Evitare):

- **Non sovrascrivere i dati utente**: L'inizializzazione all'avvio deve controllare se il DB ha dati esistenti prima di popolare
- **Non rimuovere l'entità StampaFilamento**: È essenziale per la relazione molti-a-molti tra stampe e filamenti con peso specifico
- **Non dimenticare le convalide RB-2**: Impedire il salvataggio stampa se peso consumato > residuo bobina
- **Non ignorare l'enum problema_comune**: Deve contenere esattamente gli **8 valori** specificati RF-14 (Warping, Stringing, Ritiro, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle) — **diverso da esito** (9 valori)
- **Non connettere LLM reale nei test**: Usare sempre mock per `NvidiaLlmClient` in `service/` e nessun backend reale nei test di `app/`
- **Non reintrodurre dipendenze tra `app/pom.xml` e `com.printlab:service`**: i due moduli devono restare indipendenti
- **Non versionare `service/config/application.properties`**: pena penalizzazione di 1 punto alla consegna
- **Non registrare S1/S2 sia come globale sia per-filamento**: verrebbero notificati due volte per lo stesso evento

### Bisogni Futuri (da completare prima della consegna):

- **Fase 10 (Testing)**: scrivere unit test eseguibili con `mvn test` sia in `service/` (RB1–RB6 + LLM mockato) sia in `app/` (aggiungendo JUnit 5 in `app/pom.xml`, senza backend né LLM reale)
- **Documentazione di consegna**:
  - rinominare `docs/PLAN.md` → `docs/PIANO.md`
  - compilare `README.md` con i comandi esatti (`mvn spring-boot:run`, `mvn javafx:run`, `mvn test`)
  - aggiungere nel repository il prompt/script usato per generare `initial-data.json`
  - redigere `docs/RELAZIONE.md` (o `.pdf`) e la presentazione pitch (5 minuti) in `docs/`

## Modifica Recenti

- **MODELLO_DATI.md** creato con modello dati completo che soddisfa tutti i requisiti RF1-RF16 e RB1-RB6
- **API.md** creato con documentazione completa 8 sezioni: health, inizializza, diagnosis, filamenti CRUD, stampe CRUD, RB-5 consumo-materiale, RB-6 percentuale, codici errore, esempi curl
- **DESIGN.md** creato con 4 design patterns: Chain of Responsibility (validazione RB), Observer (allerta basso livello + refresh GUI), Facade (interfaccia unica 3 UI), Reflection (validazione LLM con ciclo revisione)
- **PLAN.md** creato con piano di sviluppo completo: 42 task, 10 fasi, 46 sessioni
- Aggiunta distinzione chiara tra inizializzazione automatica all'avvio (DB non esiste/vuoto → popola, DB con dati → non fa nulla) vs bottone manuale "Inizializza DB" (sempre reset completo)
- Modellazione relazione molti-a-molti tramite entità di associazione StampaFilamento
- **Fix coerenza**: `problema_comune` come ENUM 8 valori RF-14 (diverso da `esito` 9 valori)
- **Fix API.md**: typo `calcolo_coerente`, unificato `GET /stampe` con filtri opzionali
- **Testing requirements**: FASE 10 con 5 task, mock LLM obbligatorio in entrambi i moduli, esecuzione `mvn test` in `/service` e `/app`
- **Aggiornamento configurazione**: spostato il file `application.properties` con proprietà NVIDIA/LLM in `service/config/application.properties` (escluso da git); aggiornato `AGENTS.md` con le proprietà `nvidia.api.key`, `llm.base-url`, `llm.model`
- **Task 1.3 completato**: `service/src/main/resources/data/initial-data.json` popolato con 50 record di esempio (13 filamenti PLA/PETG/ABS/TPU, 12 stampe, 25 relazioni StampaFilamento) — nessun dato fasullo, pesi coerenti tra filamenti, stampe e relazioni
- **Task 4.1 completato**: `FilamentoObserver`, `FilamentoEvent`, `ObservationManager` in `com.printlab.observer` (infrastruttura pattern Observer)
- **Task 4.2 completato**: `FilamentoObservable` in `com.printlab.model.observable` - wrapper Subject attorno a `Filamento`, notifica cambiamenti `peso_residuo` e `soglia_allarme`
- **Task 4.3 completato**: 3 controller UI in `com.printlab.ui.controller` (`CtrlS1_Panoramica`, `CtrlS2_Stampe`, `CtrlS3_DettaglioBobine`) + `StatoIndicatore` enum; S1/S2 osservatori globali, S3 osservatore per-filamento; rimosso `stimaDaEvento` (fallback non necessario)
- **`Rb4Handler` modificato**: integra effettivamente `ObservationManager`, pubblica `FilamentoEvent(TipoModifica.PESO_RESIDUO)` quando un filamento scende sotto soglia (non più solo commento todo)
- **Configurazione build**: `service/pom.xml` con `spring-boot-maven-plugin` classifier `exec` per jar regolare + fat jar; `app/pom.xml` con dipendenza `com.printlab:service`; rimosso `module-info.java` da `app`
- **Task 5.1 completato**: `PrintLabFacade` in `com.printlab.facade` — interfaccia unificata per UI con metodi `inizializzaDatabase()`, `caricaFilamenti()`, `salvaStampa()`, `eliminaBobina()`, `cercaStampe()`, `getStatoSalute()`, `ottieniConsumoMateriale()`, `ottieniPercentualeFilamento()`
- **Task 5.2 completato**: `FilamentoService` in `com.printlab.service` — CRUD filamenti con validazione nome univoco (RF-1, RF-8), soglia allarme default 100g (RB-4), eliminazione bloccata per stampe negli ultimi 30 giorni, calcolo percentuale utilizzo (RB-6); aggiunta query `countAssociazioniRecenti` a `StampaFilamentoRepository`
- **Task 5.3 completato**: `StampaService` completato con metodi di lettura `trovaTutti()`, `trovaPerId()`, `cercaStampe()` con filtri RF-10 (nome, esito, materiale, date), `calcolaConsumoTotalePerStampa()` per il consumo totale per stampa
- **Task 6.3 completato**: `DiagnosisValidator` in `com.printlab.llm` — validatore/critico della diagnosi LLM che verifica schema JSON completo, coerenza parametri (temperatura ugello/piatto) vs materiale (PLA vs ABS, ecc.) e range fisici plausibili; restituisce `DiagnosisValidationResult` con esito e lista errori per il ciclo reflection (Task 6.4)
- **Task 6.4 completato**: `DiagnosisReflectionLoop` e `DiagnosisFallback` in `com.printlab.llm` — ciclo Generatore → Validatore → revisione con max 3 iterazioni; invia feedback specifico al Generatore quando non valido; fallback amichevole (RF-7) quando esaurite le iterazioni o errore generatore; `DiagnosisGenerator` esteso con overload che accetta feedback per la revisione del prompt
- **Task 6.5 completato**: `LlmDiagnosisService` in `com.printlab.llm` — orchestratore del flusso diagnosi: recupera materiale della stampa, esegue `DiagnosisReflectionLoop`, salva `llm_diagnosis_json` su `Stampa3D` se valida, restituisce `DiagnosisResponse` strutturata o fallback amichevole (RF-7)
- **Task 7.1-7.7 completati**: 7 REST controller in `com.printlab.controller` che espongono tutti gli endpoint documentati in `docs/API.md`, delegando la logica a `PrintLabFacade` e `LlmDiagnosisService`; DTO `DiagnosisApiRequest` e `StampaCreazioneRequest` nel package `com.printlab.controller.dto`
- **Task 8.1 completato**: `DatabaseInitializer` in `com.printlab.service` — implementa `CommandLineRunner` per l'inizializzazione automatica del DB all'avvio del servizio Spring Boot; delega a `PrintLabFacade.inizializzaDatabase()` (popola solo se DB non esiste o è vuoto, lascia invariato se ha dati)
- **Task 9.1 completato**: setup JavaFX — rimosso `nbactions.xml` (file specifico NetBeans non necessario al build), verificata compilazione `mvn compile` nel modulo `app`
- **Task 9.2 completato**: schermata S1 – Panoramica Generale coerente con `docs/SPEC.md` sezione 4, con restyling grafico dark theme AtlantaFX PrimerDark:
  - `app/pom.xml`: aggiunta dipendenza `io.github.mkpaz:atlantafx-base:2.0.1`
  - `App.java`: attivazione tema globale `PrimerDark` prima di creare la `Scene`, caricamento `styles.css`, dimensioni 1180x720 con minWidth 960 / minHeight 600
  - `primary.fxml`: layout moderno a Top Bar + 3 card (sinistra filamenti, centro stampe, destra Diagnosi AI), colori #0d1117 / #161b22 / #30363d, angoli arrotondati, pulsanti con classi AtlantaFX (`accent`, `button-outlined`), area diagnosi monospace `editable="false"`; rispettati tutti i vincoli FXML JavaFX 21 (`xmlns="http://javafx.com/javafx/21"`, `VBox.vgrow="ALWAYS"`, `BorderPane.margin` con `<Insets>`, `HBox.hgrow="ALWAYS"`)
  - `PrimaryController.java`: ListView filamenti con pallino colorato (ROSSO/GIALLO/VERDE), nome in grassetto, marca/materiale secondario, ProgressBar sottile per residuo (`pesoResiduo / pesoOriginale`) e testo "Xg / Yg"; TableView colonna esito come badge/pill arrotondato (verde SUCCESSO, rosso FALLIMENTO, arancione altri difetti); nessun uso di switch expression o pattern matching instanceof
  - `styles.css` (nuovo): colori dark theme, badge esito, progress bar colorate, area diagnosi monospace, pulsante outlined
  - Nessuna modifica al modulo `service/`; tutti gli `fx:id` e handler `onAction` mantenuti invariati
  - **Task 9.3 completato**: schermata S2 – Aggiungi Stampa / Visualizza Stampe coerente con `docs/SPEC.md` sezione 4:
    - `secondary.fxml` riscritto con layout S2 (Top Bar, card sinistra form registrazione stampa, card centro storico stampe)
    - `SecondaryController.java` riscritto: caricamento filamenti disponibili con checkbox + campo peso consumato per ciascuna, ComboBox esito (EsitoStampa), pulsante "Salva Stampa" che invoca `PrintLabFacade.salvaStampa()` con validazione RB-1/RB-2/RB-3, tabella storico stampe con colonne Nome/Bobine usate/Peso totale/Esito/Residuo bobine, pulsante "Torna a Panoramica"
    - `App.java`: aggiunto `setRootAndGetController()` per passaggio `PrintLabFacade` tra schermate
    - `PrimaryController.handleNuovaStampa()` aggiornato per passare il facade al controller di S2
    - Tema scuro rispettato (classi CSS: top-bar, card, card-title, card-subtitle, status-label, accent, button-outlined, esito-badge)
    - Nessuna modifica al modulo `service/`; vincoli FXML JavaFX 21 rispettati; nessun switch expression o pattern matching instanceof
  - **Task 9.4 completato**: schermata S3 – Dettaglio Bobine con Filtri coerente con `docs/SPEC.md` sezione 4:
    - `s3.fxml` riscritto con layout S3 (Top Bar, card sinistra filtri + tabella bobine, card centro form modifica + statistiche rapide)
    - `S3Controller.java` creato: filtri live su nome/marca/materiale, tabella bobine con colonne Nome/Marca/Colore/Materiale/Peso Orig/Peso Res/Peso Cons/Azioni, context menu (tasto destro) per eliminazione (RF-9), form modifica bobina con salvataggio (RF-8), statistiche rapide (totale/residuo/sotto soglia), pulsante "Nuova Stampa da Bobina" che apre S2 pre-selezionando la bobina
    - `S2Controller.selezionaFilamentoIniziale()` aggiunto per pre-selezione bobina da S3
    - `App.setRootAndGetController()` già presente per passaggio facade tra schermate
    - Tema scuro rispettato (classi CSS esistenti: top-bar, card, card-title, card-subtitle, status-label, accent, button-outlined)
    - Nessuna modifica al modulo `service/`; vincoli FXML JavaFX 21 rispettati; nessun switch expression o pattern matching instanceof
  - **Task 9.5 completato**: orchestrazione completa delle 3 schermate e rename file:
    - Rinominati `primary.fxml` → `s1.fxml` e `PrimaryController.java` → `S1Controller.java`
    - Rinominati `secondary.fxml` → `s2.fxml` e `SecondaryController.java` → `S2Controller.java`
    - `App.java` riscritto per caricare `s1.fxml` come view principale e orchestrare il passaggio del `PrintLabFacade` tra tutte le schermate tramite `setRootAndGetController()`
    - Tutti i controller aggiornati: S1 apre S2 (`setRootAndGetController("s2")`), S2 torna a S1 (`setRoot("s1")`), S3 torna a S1 (`setRoot("s1")`) e apre S2 con bobina pre-selezionata (`setRootAndGetController("s2")`)
    - `PrintLabFacade` collegato a tutte e 3 le schermate (S1, S2, S3) tramite `setFacade()` per l'accesso ai dati backend
    - Verifica compilazione `mvn clean compile` e avvio runtime OK senza eccezioni
  - **Navbar di navigazione (completamento Task 9.5)**: aggiunta barra di navigazione nella Top Bar di tutte e tre le schermate con pulsanti "S1 Panoramica", "S2 Stampe", "S3 Bobine". Il pulsante della schermata attiva ha stile `accent`, gli altri `button-outlined`. Cliccando si cambia view passando il `PrintLabFacade` e, quando appropriato, ricaricando i dati o pre-selezionando la bobina.
    - `s1.fxml`, `s2.fxml`, `s3.fxml`: aggiunti bottoni `btnNavS1`, `btnNavS2`, `btnNavS3` nella top bar con classe CSS `navbar`
    - `S1Controller.java`: aggiunti `handleNavS2()`, `handleNavS3()`, campi `@FXML` per i bottoni nav, `caricaDati()` reso `public`
    - `S2Controller.java`: aggiunti `handleNavS1()`, `handleNavS3()`, campi `@FXML` per i bottoni nav
    - `S3Controller.java`: aggiunti `handleNavS1()`, `handleNavS2()`, campi `@FXML` per i bottoni nav
    - `App.java`: `getController()` restituisce ora `Object` con controllo `instanceof S1Controller` per l'iniezione del facade
    - `styles.css`: classe `.navbar` già ereditata dallo stile dei pulsanti esistenti (`accent`, `button-outlined`)
  - **Refactoring client-server REST (Task 9.5 completato - comunicazione app↔service)**:
    - `app/pom.xml`: aggiunta dipendenza `com.google.code.gson:gson:2.10.1`
    - `ServizioException.java` (nuovo): eccezione checked con `statusCode` e `message` estratto dal campo JSON `"errore"`
    - `EsecutoreAsincrono.java` (nuovo): utility con `esegui(Callable, Consumer, Consumer)` su thread daemon, callback sul JavaFX Application Thread
    - `PrintLabClient.java` (nuovo): unico punto di accesso REST con `INDIRIZZO_SERVIZIO`, `HttpClient` (10s default, 30s diagnosi), `Gson` con 4 adapter (LocalDateTime, EsitoStampa, ProblemaComune, Materiale). Espone: `getFilamenti`, `getFilamento`, `creaFilamento`, `aggiornaFilamento`, `eliminaFilamento`, `getStampe`, `cercaStampe`, `creaStampa`, `inizializzaDb`, `generaDiagnosi`. Gestione errori centralizzata con `ServizioException`.
    - `App.java`: rimosso `PrintLabFacadeHolder` e logica di iniezione facade; navigazione tra `s1`/`s2`/`s3` tramite `setRoot()` / `setRootAndGetController()`
    - `S1Controller.java`, `S2Controller.java`, `S3Controller.java`: sostituito `PrintLabFacade facade` con `PrintLabClient client`; `initialize()` chiama sempre `caricaDati()` via `EsecutoreAsincrono`; tutte le operazioni utente usano `EsecutoreAsincrono` + `client` con gestione errori `400`/`409`/`422`; rimossi `setFacade()` e controlli `facade == null`
    - Nessuna modifica al modulo `service/`; FXML e `styles.css` non modificati; tutti gli `fx:id` e `onAction` mantenuti intatti; nessun `switch` expression né `instanceof` pattern matching
  - **Pulizia bottoni e centratura navbar (completamento Task 9.5)**:
    - `s1.fxml`: rimosso bottone "Nuova Stampa" (`btnNuovaStampa`) e relativo handler `handleNuovaStampa()`; navbar centrata con `Region` su entrambi i lati
    - `s2.fxml`: rimosso bottone "Torna a Panoramica" (`btnTornaS1`) e relativo handler `handleTornaS1()`; navbar centrata
    - `s3.fxml`: rimossi bottoni "Torna a Panoramica" (`btnTornaS1`) e "Nuova Stampa da Bobina" (`btnNuovaStampaDaBobina`) con relativi handler; navbar centrata
    - Navbar ora centrata orizzontalmente nella Top Bar di tutte e tre le schermate grazie a due `Region HBox.hgrow="ALWAYS"` che la incorniciano
  - **Aggiornamenti 27 dicembre 2026 (conformità specifiche, disaccoppiamento e fix E2E)**:
    - **LLM & Configurazione**: rinominata proprietà chiave API in `llm.api-key` (`NvidiaLlmClient`, `PrintLabFacade`, `service/config/application.properties`), disabilitato thinking (`chat_template_kwargs: {enable_thinking: false}`) e configurati timeout HTTP (10s/30s) su `RestTemplate`, aggiunto `@JsonProperty` in `DiagnosisResponse`, aggiornato DB MySQL su `127.0.0.1` con nome = matricola, aggiornato `.gitignore` per `/service/config/`
    - **Endpoint `/health` e `/inizializza`**: `"stato": "ok"` minuscolo e aggiunta chiave `"associazioni"` dentro `"record"` in entrambi gli endpoint (50 record totali visibili: 13 bobine + 12 stampe + 25 associazioni)
    - **Disaccoppiamento client-server**: rimossa la dipendenza `com.printlab:service` da `app/pom.xml`; creati DTO/enum (`com.printlab.app.model.*`) e Observer (`com.printlab.app.observer.*`) lato client; rimosso l'Observer lato server (`com.printlab.observer`, `FilamentoObservable`) mantenendo `Rb4Handler` nella Chain of Responsibility; aggiornato `docs/DESIGN.md`
    - **Fix S2 (registrazione stampe)**: rimosse colonne duplicate in `s2.fxml`, abilitata editabilità tabella + `CheckBoxTableCell` + binding `TextField` in `S2Controller`; in `StampaService.salvaStampa()` calcolati `consumoTotaleFilamento` e `dataCreazione` prima del salvataggio (evita errore `@NotNull` su `POST /stampe`)
    - **Fix S3 (creazione ed eliminazione bobine)**: aggiunto pulsante `+ Nuova Bobina` in `s3.fxml` e gestione dual-mode creazione/modifica in `S3Controller`; inizializzati i campi derivati `@NotNull` in `FilamentoService.salva()`; corretto `ContextMenu` dedicato per riga in `S3Controller`; aggiunta `deleteByIdFilamento` in `StampaFilamentoRepository`/`FilamentoService` per rimuovere associazioni > 30 giorni prima della DELETE; corretto `SELECT COUNT(sf)` → `SELECT COUNT(*)` nella query SQL nativa `countAssociazioniRecenti`

Gli agenti sono incoraggiati a leggere prima `docs/SPEC.md` per comprendere appieno i requisiti prima di apportare modifiche al codice o al modello dati.