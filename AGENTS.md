# AGENTS.md: Contexto e Istruzioni per Agenti su PrintLab

## Panoramica Progetto

Questo progetto consiste nella costruzione di un'applicazione **JavaFX** con un backend **Spring Boot** per la gestione di bobine di filamento per stampa 3D e il tracciamento delle stampe. L'applicazione funziona con un database **MySQL locale** e un singolo utente, senza funzionalità di autenticazione o ruoli multipli.

## Stato Attuale

- **Data di creazione**: 17 dicembre 2026
- **Ultimo aggiornamento**: 29 dicembre 2026 (Fase 10 completata: task 10.1-10.4 eseguite, task 10.5 rimossa; documentazione di consegna in corso)
- **Progetto**: 3D Printing Filament & Print Management Application
- **File principali**:
  - `docs/SPEC.md` - Specifiche complete del progetto (246 righe)
  - `docs/MODELLO_DATI.md` - Modello dati completo (soddisfa RF1-RF16 e RB1-RB6)
  - `docs/API.md` - Documentazione completa endpoint REST (8 sezioni + 2 nuovi endpoint per bobine per stampa)
  - `docs/DESIGN.md` - Design patterns architetturali (Chain of Responsibility, Facade, Reflection)
  - `docs/PIANO.md` - Piano di sviluppo (42 task, 10 fasi, 46 sessioni)
  - `AGENTS.md` - Questo file di contesto per gli agenti
- **Fase 1 (Setup) completata**: Task 1.1, 1.2, 1.3 chiusi
- **Fase 2 (Data Layer) completata**: Task 2.1, 2.2, 2.3, 2.4 chiusi
- **Fase 3 (Chain of Responsibility) completata**: Task 3.1, 3.2, 3.3, 3.4, 3.5, 3.6 chiusi
- **Fase 4 (Observer) implementata e poi rimossa**: inizialmente spostata lato client (`com.printlab.app.observer`) dopo il disaccoppiamento `app` ↔ `service`, poi rimossa in refactoring perché le schermate ricaricano già i dati via `PrintLabClient` a ogni cambio vista
- **Fase 5 (Facade + Service) completata**: Task 5.1 (`PrintLabFacade`), Task 5.2 (`FilamentoService`), Task 5.3 (`StampaService`) chiusi
- **Fase 6 (Reflection LLM) completata**: Task 6.1–6.5 chiusi (`NvidiaLlmClient` con `llm.api-key`, thinking disabilitato, timeout HTTP 10s/30s; `DiagnosisResponse` con `@SerializedName` + `@JsonProperty`)
- **Fase 7 (REST Controllers) completata**: Task 7.1–7.7 chiusi + 2 nuovi endpoint per bobine per stampa
  - Task 7.1: `HealthController` → `GET /health` (`{"stato":"ok","record":{"bobine":...,"stampe":...,"associazioni":...},"llmConfigurato":...}`)
  - Task 7.2: `InizializzaController` → `POST /inizializza` (`{"record":{"bobine":...,"stampe":...,"associazioni":...}}`)
  - Task 7.3: `FilamentoController` → `GET/POST/PUT/DELETE /filamenti` + `GET /filamenti/{id}`
  - Task 7.4: `StampaController` → `GET/POST /stampe` + `GET /stampe/{id}` + `GET /stampe/{id}/filamenti` + `GET /stampe/filamenti`
  - Task 7.5: `ConsumoMaterialeController` → `GET /consumo-materiale`
  - Task 7.6: `PercentualeFilamentoController` → `GET /filamenti/{id}/percentuale`
  - Task 7.7: `DiagnosisController` → `POST /api/diagnosis`
- **Fase 8 (Inizializzazione Auto) completata**: Task 8.1 chiuso (`DatabaseInitializer` → `CommandLineRunner` all'avvio)
- **Fase 9 (Interfaccia JavaFX) completata**: Task 9.1–9.5 chiusi + S2 aggiornata con bobine usate per stampa
  - Shell layout con top bar e navbar fissa (`App.java`), tema scuro AtlantaFX `PrimerDark` + `styles.css`
  - Schermate `s1.fxml`/`S1Controller`, `s2.fxml`/`S2Controller`, `s3.fxml`/`S3Controller` (creazione, modifica, filtri live, eliminazione con pulsante e context menu dedicato per riga)
  - S2: colonna "Residuo Bobine" sostituita con "Data" (`dd/MM/yyyy HH:mm`); colonna "Bobine usate" popola l'elenco effettivo delle bobine (es. `"PLA Bianco (100g), PLA Nero (50g)"`, `"-"` se vuoto) caricando `GET /stampe/filamenti` in un'unica richiesta
  - Comunicazione client-server REST pura e asincrona via `PrintLabClient` + `EsecutoreAsincrono` (`Task` JavaFX); formattazione diagnosi via `DiagnosiFormatter`
  - Disaccoppiamento completo: rimossa la dipendenza Maven `com.printlab:service` da `app/pom.xml`, creati modelli/enum client-side in `com.printlab.app.*`
- **Fase 10 (Testing) completata**: task 10.1-10.4 eseguite (`mvn test` in `service/` e `app/` senza LLM reale, mock obbligatorio), task 10.5 rimossa. Documentazione di consegna da finalizzare (`README.md`, `docs/RELAZIONE.md`, presentazione pitch, provenienza dati).
  - `service/`: 52 test passati (`BUILD SUCCESS`)
  - `app/`: 45 test passati (`BUILD SUCCESS`)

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

Il file `docs/API.md` contiene la documentazione completa di tutti gli endpoint REST:

1. **Endpoint di Salute** - `GET /health` (RF-16): stato servizio, conteggio record (`bobine`, `stampe`, `associazioni`), verifica configurazione LLM NVIDIA
2. **Inizializzazione Database** - `POST /inizializza` (RF-15): popola/re-popola DB da `data/initial-data.json`, con distinzione avvio automatico vs bottone manuale
3. **Diagnosi LLM** - `POST /api/diagnosis` (RF-6): accetta id_stampa + problema_comune, chiama LLM NVIDIA, restituisce JSON strutturato o errore amichevole (RF-7)
4. **Gestione Filamenti (CRUD)** - `GET/POST/PUT/DELETE /filamenti` e `GET /filamenti/{id}`: creazione, lettura, aggiornamento, eliminazione bobine con validazioni
5. **Gestione Stampe 3D (CRUD)** - `GET/POST /stampe` e `GET /stampe/{id}`: registrazione stampe con associazione multi-bobina, filtri opzionali (nome, esito, materiale, date)
   - **`GET /stampe/{id}/filamenti`**: restituisce `200 OK` con l'elenco delle bobine usate nella stampa (oggetti JSON `{"idFilamento": ..., "nomeFilamento": "...", "materiale": "...", "pesoConsumato": ...}`), oppure `404 Not Found` se la stampa non esiste
   - **`GET /stampe/filamenti`**: restituisce `200 OK` con una mappa JSON `{ "<idStampa>": [ { "idFilamento": ..., "nomeFilamento": "...", "materiale": "...", "pesoConsumato": ... } ] }` contenente le bobine usate per tutte le stampe (usato da S2 per caricare lo storico in una sola richiesta)
6. **Regole Business RB-5** - `GET /consumo-materiale`: consumo cumulativo raggruppato per materiale con query SQL equivalente
7. **Regole Business RB-6** - `GET /filamenti/{id}/percentuale`: calcolo percentuale utilizzo + campo `calcolo_coerente` per verificare coerenza dati
8. **Riepilogo Codici Errore** - Tabella completa: 200, 400, 404, 409 (RB-3), 422 (RB-2), 500
9. **Esempi Completi** - Flussi curl per registrazione stampa, inizializzazione DB, gestione errori

Formati risposta chiave:
- `/health` → `{"stato": "ok", "record": {"bobine", "stampe", "associazioni"}, "llmConfigurato": true|false}`
- `/inizializza` → `{"record": {"bobine", "stampe", "associazioni"}}`
- `/api/diagnosis` → JSON diagnosi (campi `snake_case`: `problema`, `gravita`, `cause_possibili`, `soluzione`, `azioni_consigliate`, `parametri_raccomandati`) o `{"errore": "messaggio amichevole"}`
- `/stampe/{id}/filamenti` → Array di oggetti `{idFilamento, nomeFilamento, materiale, pesoConsumato}`; `404` se stampa inesistente
- `/stampe/filamenti` → Mappa `{ "<idStampa>": [ {idFilamento, nomeFilamento, materiale, pesoConsumato} ] }`
- `/consumo-materiale` → Array per materiale con consumoTotale, pesoTotaleOriginale, residuoTotale
- `/filamenti/{id}/percentuale` → `{id, nome, peso_originale, peso_residuo, peso_consumato, percentuale_utilizzo, calcolo_coerente}`

### Design Patterns Architetturali (DESIGN.md)

Il file `docs/DESIGN.md` documenta 3 pattern principali adottati per risolvere problemi architetturali specifici:

1. **Chain of Responsibility** - Validazione regole business RB-1→RB-6 prima salvataggio stampa
   - Handler sequenziali: RB-2 (peso ≤ residuo) → RB-3 (somma ≤ totale) → RB-1 (aggiorna residuo) → RB-4 (allarme soglia)
   - Restituisce errori specifici: 422 (RB-2), 409 (RB-3)
   - Package `com.printlab.validation`: `ValidationHandler`, `ValidationChain`, `PrintValidationChain`, `ValidationContext`, `ValidationException` + handler `Rb1Handler`, `Rb2Handler`, `Rb3Handler`, `Rb4Handler`
   - `Rb4Handler` registra in `ValidationContext` gli id dei filamenti scesi sotto soglia di allarme

2. **Facade** - Interfaccia unica per 3 UI JavaFX (S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine)
   - Lato server (`service`): `PrintLabFacade` nasconde la complessità backend (inizializzazione, caricamento dati, salvataggio con validazione, filtraggio, health check, consumo materiale, percentuale filamento, filamenti per stampa) delegando a `FilamentoService` e `StampaService`
   - Lato client (`app`): `PrintLabClient` funge da Client Facade HTTP/Gson (unico punto in cui è definito `INDIRIZZO_SERVIZIO`), invocato in modo asincrono tramite `EsecutoreAsincrono`

3. **Reflection (Agentic)** - Validazione e revisione diagnosi LLM su `POST /api/diagnosis`
   - Ciclo Generatore (LLM NVIDIA) → Validatore/Critico (schema JSON + coerenza materiale) → Revisione mirata → Salvataggio o fallback amichevole
   - Garantisce output strutturato valido e parametri coerenti col materiale (es. temperature PLA vs ABS)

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

### `StampaService` (Task 5.3 - Fase 5)

Package `com.printlab.service`, annotato `@Service` + `@Transactional`. Espone:

- `salvaStampa(Stampa3D, List<FilamentoConsumo>)` - registra stampa con catena di validazione RB-1→RB-4
- `trovaTutti()` - lista tutte le stampe
- `trovaPerId(Long id)` - recupera una stampa per id
- `cercaStampe(...)` - filtri RF-10 (nome, esito, materiale, date)
- `calcolaConsumoTotalePerStampa(Long)` - consumo totale per stampa
- `trovaFilamentiPerStampa(Long idStampa)` - bobine usate da una stampa (`@Transactional(readOnly = true)`, `IllegalArgumentException` se inesistente)
- `trovaFilamentiPerTutteLeStampe()` - mappa idStampa → elenco bobine, senza query N+1 (`@Transactional(readOnly = true)`)

Query aggiunte a `StampaFilamentoRepository`:
- `countAssociazioniRecenti(Long idFilamento, LocalDateTime dataLimite)` - conta associazioni con stampe recenti (SQL nativo `SELECT COUNT(*)`, per blocco eliminazione 30 giorni)
- `deleteByIdFilamento(Long idFilamento)` - rimuove associazioni storiche (> 30 giorni) prima della cancellazione del filamento per rispettare il vincolo FK MySQL

### DTO `StampaFilamentoDettaglioDto` (Backend)

Package `com.printlab.controller.dto`. Java puro, costo costruttore vuoto + completo, getter/setter, `equals`/`hashCode`/`toString`. Campi:
- `Long idFilamento`
- `String nomeFilamento`
- `String materiale`
- `BigDecimal pesoConsumato`

### Modulo JavaFX `app` (client-side)

Package `com.printlab.app`:

- `App.java` - Shell layout JavaFX + tema `PrimerDark` + top bar/navbar fissa (`btnNavS1`, `btnNavS2`, `btnNavS3`), `setRoot()` / `setRootAndGetController()` per navigazione s1/s2/s3
- `PrintLabClient.java` - unico punto di accesso REST con `INDIRIZZO_SERVIZIO`, `HttpClient` (10s default, 30s diagnosi), `Gson` con 4 adapter (LocalDateTime, EsitoStampa, ProblemaComune, Materiale). Costruttori: `PrintLabClient()` e `PrintLabClient(String baseUrl)`. Espone: `getFilamenti`, `getFilamento`, `creaFilamento`, `aggiornaFilamento`, `eliminaFilamento`, `getStampe`, `cercaStampe`, `creaStampa`, `inizializzaDb`, `generaDiagnosi`, `getFilamentiPerStampa(long)`, `getFilamentiPerTutteLeStampe()`. Gestione errori centralizzata con `ServizioException`.
- `EsecutoreAsincrono.java` - utility con `esegui(Callable, Consumer, Consumer)` su thread daemon, callback sul JavaFX Application Thread
- `ServizioException.java` - eccezione checked con `statusCode` e `message` estratto dal campo JSON `"errore"`
- `S1Controller.java` - Schermata S1 - Panoramica + Diagnosi AI (usa `DiagnosiFormatter.costruisciNodi(...)`)
- `S2Controller.java` - Schermata S2 - Registra/Visualizza Stampe (tabella editabile). Tabella storico con colonne: Nome, Data, Bobine usate, Peso Totale (g), Esito. Carica `getFilamentiPerTutteLeStampe()` in background e popola `colBobineUsate` con elenco formattato (o `"-"` se vuoto)
- `S3Controller.java` - Schermata S3 - Filtri, Creazione, Modifica, Eliminazione Bobine
- `DiagnosiFormatter.java` - formattazione della risposta JSON diagnosi in nodi `Text` per `TextFlow` (metodo pubblico `costruisciNodi(String)`)
- `model/` - DTO client-side: `Filamento`, `Stampa3D`, `StampaFilamentoDettaglio`, `enums/` (`EsitoStampa` 9 valori, `ProblemaComune` 8 valori RF-14, `Materiale`)
- `observer/` - package observer lato client (eredità dal refactoring Fase 4, non più usato attivamente)
- `s1.fxml`, `s2.fxml`, `s3.fxml`, `styles.css` in `src/main/resources/com/printlab/app/`

### DTO `StampaFilamentoDettaglio` (Client)

Package `com.printlab.app.model`. Java puro, stesso schema del DTO backend (`idFilamento`, `nomeFilamento`, `materiale`, `pesoConsumato`) + costruttori, getter/setter, `equals`/`hashCode`/`toString`. Include helper `formattaRiepilogo()` che restituisce es. `"PLA Bianco (100g)"` usando `pesoConsumato.stripTrailingZeros().toPlainString()`.

### Endpoint API Importanti:

- **GET /health** (RF-16): `{"stato": "ok", "record": {"bobine", "stampe", "associazioni"}, "llmConfigurato"}`
- **POST /inizializza** (RF-15): Popola/re-popola database da file JSON → `{"record": {"bobine", "stampe", "associazioni"}}`
- **POST /api/diagnosis** (RF-6): Diagnosi LLM NVIDIA → JSON strutturato (`snake_case`) o errore amichevole; `500` con `{"errore": "..."}` se chiave API non configurata
- **GET /stampe** (RF-10): Con filtri opzionali (nome, esito, materiale, data_inizio, data_fine)
- **POST /stampe** (RF-3): Validazione RB-2 (422) e RB-3 (409)
- **GET /stampe/{id}**: Dettaglio stampa; `404` se inesistente
- **GET /stampe/{id}/filamenti**: `200 OK` con elenco bobine usate; `404` se stampa inesistente
- **GET /stampe/filamenti**: `200 OK` con mappa idStampa → elenco bobine usate (per S2 storico)
- **GET /consumo-materiale** (RB-5): Consumo cumulativo per materiale
- **GET /filamenti/{id}/percentuale** (RB-6): Percentuale utilizzo bobina + `calcolo_coerente`

### Piano di Sviluppo (PIANO.md)

Il file `docs/PIANO.md` contiene il piano di sviluppo completo con **42 task** suddivisi in **10 fasi** per **46 sessioni** di lavoro:

**Fasi principali:**
1. **Setup** (3 task) - Progetto Spring Boot + JavaFX, MySQL, JSON dati iniziali
2. **Data Layer** (4 task) - Entità JPA (Filamento, Stampa3D, StampaFilamento) + Repository
3. **Chain of Responsibility** (6 task) - Validazione RB-1→RB-6 con handler sequenziali
4. **Observer** (3 task) - Notifiche livello basso filamento (implementata e poi rimossa in refactoring dopo il disaccoppiamento REST)
5. **Facade + Service** (3 task) - PrintLabFacade, FilamentoService, StampaService
6. **Reflection LLM** (5 task) - Ciclo Generatore→Validatore→Revisione per diagnosi
7. **REST Controllers** (7 task) - 7 endpoint API completi + 2 nuovi endpoint per bobine per stampa ✅ completata
8. **Inizializzazione Auto** (1 task) - DatabaseInitializer all'avvio ✅ completata
9. **JavaFX UI** (5 task) - S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine, Navigazione ✅ completata
10. **Testing** (4 task) - Test SENZA connessione LLM NVIDIA (mock obbligatorio) ✅ completata

**Requisiti Testing (FASE 10 - completata):**
- **Task 10.1** ✅ (modulo `/service`): Unit test puri su Chain of Responsibility + test `@SpringBootTest` su database H2 in memoria per `PrintLabFacade`, `FilamentoService`, `StampaService`, `DatabaseInitializer` (package `com.printlab.service`) - `cd /service && mvn test`
- **Task 10.2** ✅: Test LLM Reflection Pattern con **mock NvidiaLlmClient** (risposta simulata, no connessione reale) in package `com.printlab.llm`
- **Task 10.3** ✅: Test integrazione API con `@SpringBootTest` + `@AutoConfigureMockMvc` + `MockMvc` su H2, `@MockitoBean NvidiaLlmClient`, coprendo anche `GET /health`, `POST /api/diagnosis` senza chiave API e i nuovi endpoint `GET /stampe/{id}/filamenti` e `GET /stampe/filamenti`
- **Task 10.4** ✅ (modulo `/app`): Unit test JUnit 5 puri (nessun TestFX) sui modelli client (`Filamento`, `Stampa3D`, `StampaFilamentoDettaglio`, enum, indicatori `ROSSO`/`GIALLO`/`VERDE`), `DiagnosiFormatter.costruisciNodi(...)` e `PrintLabClient` tramite server HTTP fittizio del JDK (`com.sun.net.httpserver.HttpServer`) su porta effimera - `cd /app && mvn test`

## Dipendenze approvate per i test (Fase 10)

Sono approvate **esclusivamente** le seguenti dipendenze di test, da aggiungere con `<scope>test</scope>`:

- `com.h2database:h2` in `service/pom.xml` (database H2 in memoria con `MODE=MySQL` per i test `@SpringBootTest`)
- `org.junit.jupiter:junit-jupiter` e `maven-surefire-plugin` in `app/pom.xml` (test JUnit 5 puri nel modulo JavaFX)

**Vietato** aggiungere TestFX, REST Assured o Lombok ai moduli di test.

## Scelte di Implementazione (Fase 2 - Data Layer)

Le entità JPA e i repository sono stati implementati in **Java puro senza Lombok**:
- Ogni entità ha costruttore default, costruttore con tutti gli argomenti, getter/setter espliciti, `equals()`, `hashCode()` e `toString()` scritti a mano
- **Nessuna dipendenza Lombok** nei `pom.xml`
- I tipi numerici per i pesi usano `BigDecimal` (non `int` né `double`) per evitare errori di arrotondamento su calcoli decimali (percentuale utilizzo, consumo cumulato) e per mappare correttamente le colonne `DECIMAL` di MySQL
- I repository estendono solo `JpaRepository` (rimosso `JpaSpecificationExecutor`, non necessario per le query attuali)
- Le query di aggregazione per RB-5 usano **SQL nativo** (`@Query(nativeQuery = true)`) sui nomi delle tabelle reali (`filamenti`, `stampe_filamento`) con subquery di aggregazione
- Enums nel package `com.printlab.model.enums`: `EsitoStampa.java`, `Materiale.java`, `ProblemaComune.java`
- `FilamentoListener` in `com.printlab.model.listener` per callback JPA sull'entità `Filamento`

## Scelte di Implementazione (Fase 6 - Reflection LLM)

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
   - `/stampe/{id}/filamenti` → Array `{idFilamento, nomeFilamento, materiale, pesoConsumato}`; `404` se stampa inesistente
   - `/stampe/filamenti` → Mappa `{ "<idStampa>": [ ... ] }`
   - **NON modificare** il formato di risposta degli endpoint esistenti (`GET /stampe`, `POST /stampe`, `GET /stampe/{id}`) per non rompere i test e il resto della UI

5. **Mantenere la relazione entità**: L'entità `StampaFilamento` deve rimanere come ponte tra `Filamento` e `Stampa3D` per supportare:
   - Stampe con più materiali/bobine contemporaneamente
   - Tracciamento peso consumato per ciascuna combinazione
   - Calcolo statistiche per materiale (RB-5)

6. **Testing senza LLM reale**: Tutti i test automatizzati (unit + integration) in **entrambi i moduli** (`service/` e `app/`) devono usare **mock per NvidiaLlmClient** (e nessun backend reale in `app/`) - nessuna connessione al modello NVIDIA reale durante i test.

7. **Proprietà LLM (configurazione esterna)**:
   - I nomi delle proprietà **devono essere esattamente**: `llm.base-url`, `llm.model` (in `service/src/main/resources/application.properties`) e **`llm.api-key`** (SOLO nel file esterno `service/config/application.properties`).
   - La cartella `/service/config/` è esclusa da Git tramite `.gitignore` (non versionare mai la chiave API).
   - Il database MySQL locale in `service/src/main/resources/application.properties` punta a `127.0.0.1:3306/<matricola>` con `root`/`root`.

8. **Disaccoppiamento client-server (`app` ↔ `service`)**:
   - `app/pom.xml` **non** deve avere alcuna dipendenza da `com.printlab:service`: i due progetti Maven devono compilare ed eseguirsi indipendentemente (`cd service && mvn spring-boot:run`, `cd app && mvn javafx:run`).
   - `app` usa i propri DTO/enum client-side in `com.printlab.app.model` e comunica col backend solo via HTTP/JSON tramite `PrintLabClient` + `EsecutoreAsincrono`.

### Struttura File Importante:

```
PrintLab/
├── docs/
│   ├── SPEC.md          # Specifiche complete (non modificare)
│   ├── MODELLO_DATI.md  # Modello dati (soddisfa RF1-RF16, RB1-RB6)
│   ├── API.md           # Documentazione completa endpoint REST (incl. /stampe/{id}/filamenti e /stampe/filamenti)
│   ├── DESIGN.md        # Design patterns architetturali (aggiornato)
│   └── PIANO.md         # Piano di sviluppo (42 task, 10 fasi, 46 sessioni)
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
│       │   ├── StampaController.java          # Task 7.4 - CRUD /stampe + /stampe/{id}/filamenti + /stampe/filamenti
│       │   ├── ConsumoMaterialeController.java # Task 7.5 - GET /consumo-materiale
│       │   ├── PercentualeFilamentoController # Task 7.6 - GET /filamenti/{id}/percentuale
│       │   └── DiagnosisController.java       # Task 7.7 - POST /api/diagnosis
│       ├── controller/dto/
│       │   ├── DiagnosisApiRequest.java       # DTO richiesta diagnosi (id_stampa, problema_comune)
│       │   ├── StampaCreazioneRequest.java    # DTO creazione stampa con consumi filamento
│       │   └── StampaFilamentoDettaglioDto.java # DTO bobina usata da una stampa (idFilamento, nomeFilamento, materiale, pesoConsumato)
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
│       │   ├── StampaService.java             # Task 5.3 - CRUD stampe, filtri RF-10, consumo totale, trovaFilamentiPerStampa/TutteLeStampe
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
│       │   ├── S2Controller.java                # Schermata S2 - Registra/Visualizza Stampe (tabella editabile, bobine usate per stampa)
│       │   ├── S3Controller.java                # Schermata S3 - Filtri, Creazione, Modifica, Eliminazione Bobine
│       │   ├── DiagnosiFormatter.java           # Formattazione JSON diagnosi in nodi Text (costruisciNodi)
│       │   ├── model/
│       │   │   ├── Filamento.java               # DTO client-side (senza JPA)
│       │   │   ├── Stampa3D.java                # DTO client-side (senza JPA)
│       │   │   ├── StampaFilamentoDettaglio.java # DTO client-side bobina usata (idFilamento, nomeFilamento, materiale, pesoConsumato + formattaRiepilogo)
│       │   │   └── enums/
│       │   │       ├── EsitoStampa.java
│       │   │       ├── Materiale.java
│       │   │       └── ProblemaComune.java
│       │   └── observer/                        # Observer lato client (eredità refactoring Fase 4, non più usato)
│   └── src/main/resources/com/printlab/app/
│       ├── s1.fxml
│       ├── s2.fxml          # colonna "Data" aggiunta, colonna "Residuo Bobine" rimossa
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
- **Non usare TestFX, REST Assured o Lombok nei test**: dipendenze di test approvate solo `com.h2database:h2` (`service/`) e `org.junit.jupiter:junit-jupiter` + `maven-surefire-plugin` (`app/`)
- **Non usare switch expression o pattern matching `instanceof`** nel codice JavaFX `app/` (vincolo FXML JavaFX 21)
- **Non modificare il formato di risposta degli endpoint esistenti** (`GET /stampe`, `POST /stampe`, `GET /stampe/{id}`) per non rompere i test e il resto della UI

### Bisogni Futuri (da completare prima della consegna):

- **Documentazione di consegna**:
  - compilare `README.md` con i comandi esatti (`mvn spring-boot:run`, `mvn javafx:run`, `mvn test`)
  - aggiungere nel repository il prompt/script usato per generare `initial-data.json`
  - redigere `docs/RELAZIONE.md` (o `.pdf`) e la presentazione pitch (5 minuti) in `docs/`

## Modifica Recenti

- **MODELLO_DATI.md** creato con modello dati completo che soddisfa tutti i requisiti RF1-RF16 e RB1-RB6
- **API.md** creato con documentazione completa 8 sezioni: health, inizializza, diagnosis, filamenti CRUD, stampe CRUD, RB-5 consumo-materiale, RB-6 percentuale, codici errore, esempi curl
- **DESIGN.md** creato con 4 design patterns: Chain of Responsibility (validazione RB), Observer (allerta basso livello + refresh GUI), Facade (interfaccia unica 3 UI), Reflection (validazione LLM con ciclo revisione)
- **PLAN.md** creato con piano di sviluppo completo: 42 task, 10 fasi, 46 sessioni, poi rinominato in `docs/PIANO.md`
- Aggiunta distinzione chiara tra inizializzazione automatica all'avvio (DB non esiste/vuoto → popola, DB con dati → non fa nulla) vs bottone manuale "Inizializza DB" (sempre reset completo)
- Modellazione relazione molti-a-molti tramite entità di associazione StampaFilamento
- **Fix coerenza**: `problema_comune` come ENUM 8 valori RF-14 (diverso da `esito` 9 valori)
- **Fix API.md**: typo `calcolo_coerente`, unificato `GET /stampe` con filtri opzionali, campi JSON `snake_case` per diagnosi e camelCase per filamenti/stampe
- **Testing requirements**: FASE 10 con 5 task, mock LLM obbligatorio in entrambi i moduli, esecuzione `mvn test` in `/service` e `/app`, vietato TestFX/REST Assured/Lombok
- **Aggiornamento configurazione**: spostato il file `application.properties` con proprietà NVIDIA/LLM in `service/config/application.properties` (escluso da git); proprietà `llm.base-url`, `llm.model` in `application.properties` e `llm.api-key` solo in `service/config/application.properties`
- **Task 1.3 completato**: `service/src/main/resources/data/initial-data.json` popolato con 50 record di esempio (13 filamenti PLA/PETG/ABS/TPU, 12 stampe, 25 relazioni StampaFilamento) — nessun dato fasullo, pesi coerenti tra filamenti, stampe e relazioni
- **Task 5.1 completato**: `PrintLabFacade` in `com.printlab.facade` — interfaccia unificata per backend con metodi `inizializzaDatabase()`, `inizializzaDatabaseManuale()`, `caricaFilamenti()`, `salvaStampa()`, `eliminaBobina()`, `cercaStampe()`, `getStatoSalute()`, `ottieniConsumoMateriale()`, `ottieniPercentualeFilamento()`
- **Task 5.2 completato**: `FilamentoService` in `com.printlab.service` — CRUD filamenti con validazione nome univoco (RF-1, RF-8), soglia allarme default 100g (RB-4), eliminazione bloccata per stampe negli ultimi 30 giorni, calcolo percentuale utilizzo (RB-6); aggiunta query `countAssociazioniRecenti` a `StampaFilamentoRepository`
- **Task 5.3 completato**: `StampaService` completato con metodi di lettura `trovaTutti()`, `trovaPerId()`, `cercaStampe()` con filtri RF-10 (nome, esito, materiale, date), `calcolaConsumoTotalePerStampa()` per il consumo totale per stampa, `trovaFilamentiPerStampa()` e `trovaFilamentiPerTutteLeStampe()` per i nuovi endpoint
- **Task 6.1-6.5 completati**: `NvidiaLlmClient`, `DiagnosisGenerator`, `DiagnosisValidator`, `DiagnosisReflectionLoop`, `DiagnosisFallback`, `LlmDiagnosisService` in `com.printlab.llm` — ciclo Reflection con max 3 iterazioni e fallback amichevole (RF-7)
- **Task 7.1-7.7 completati**: 7 REST controller in `com.printlab.controller` che espongono tutti gli endpoint documentati in `docs/API.md`, delegando la logica a `PrintLabFacade` e `LlmDiagnosisService`; DTO `DiagnosisApiRequest` e `StampaCreazioneRequest` nel package `com.printlab.controller.dto`
- **Nuovi endpoint bobine per stampa**: `GET /stampe/{id}/filamenti` (200/404) e `GET /stampe/filamenti` (200 con mappa) in `StampaController`, `PrintLabFacade`, `StampaService`; DTO `StampaFilamentoDettaglioDto` in `com.printlab.controller.dto`; documentati in `docs/API.md` sezione 5
- **Task 8.1 completato**: `DatabaseInitializer` in `com.printlab.service` — `CommandLineRunner` per l'inizializzazione automatica del DB all'avvio; delega a `PrintLabFacade.inizializzaDatabase()` (popola solo se DB non esiste o è vuoto, lascia invariato se ha dati)
- **Task 9.1-9.5 completati**: `App.java` (shell con tema `PrimerDark`, navbar fissa, `setRoot`/`setRootAndGetController`), `s1.fxml`/`S1Controller`, `s2.fxml`/`S2Controller`, `s3.fxml`/`S3Controller`, `styles.css`; comunicazione REST pura via `PrintLabClient` + `EsecutoreAsincrono`; `DiagnosiFormatter` per la colonna Diagnosi AI; disaccoppiamento completo app ↔ service (nessuna dipendenza `com.printlab:service` in `app/pom.xml`, nessun `PrintLabFacade` iniettato nei controller UI)
- **S2 aggiornata**: colonna `colResiduoBobine` sostituita da `colDataStampa` ("Data", `dd/MM/yyyy HH:mm`, `"-"` se nulla); `colBobineUsate` popola l'elenco effettivo delle bobine usate (es. `"PLA Bianco (100g), PLA Nero (50g)"`, `"-"` se vuoto) caricando `GET /stampe/filamenti` in un'unica richiesta via `EsecutoreAsincrono`; DTO client-side `StampaFilamentoDettaglio` con `formattaRiepilogo()`; `s2.fxml` aggiornata con colonna `colDataStampa`
- **Fix E2E 27 dicembre 2026**: `PrintLabClient` con costruttore `PrintLabClient(String baseUrl)`, `EsecutoreAsincrono`, `ServizioException`; fix S2 registrazione stampe (`consumoTotaleFilamento` e `dataCreazione` calcolati prima del salvataggio); fix S3 creazione/eliminazione bobine con `deleteByIdFilamento` e query `SELECT COUNT(*)` corretta
- **Test Fase 10**: `service/` 52 test passati (`BUILD SUCCESS`), `app/` 45 test passati (`BUILD SUCCESS`); nuovi test `filamentiPerStampa200E404()` e `filamentiPerTutteLeStampe200ConMappa()` in `ApiTest.java`; nuovi test `getFilamentiPerStampa200EParsingDto()` e `getFilamentiPerTutteLeStampe200EParsingMappa()` in `PrintLabClientTest.java`

Gli agenti sono incoraggiati a leggere prima `docs/SPEC.md` per comprendere appieno i requisiti prima di apportare modifiche al codice o al modello dati.
