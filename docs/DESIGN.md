# DESIGN.md: Design Patterns del Progetto PrintLab

## Panoramica

Questo documento descrive i design pattern adottati nell'applicazione **PrintLab**, un sistema JavaFX + Spring Boot per la gestione di bobine di filamento per stampa 3D e il tracciamento delle stampe. I pattern sono stati selezionati per risolvere specifici problemi di architettura e soddisfare i requisiti funzionali e di business definiti in SPEC.md e MODELLO_DATI.md.

---

## 1. Chain of Responsibility - Validazione Regole di Business

### Pattern Adottato
**Chain of Responsibility (Catena di Responsabilità)**

### Perché è stato scelto
Il pattern Chain of Responsibility è stato scelto per la validazione delle regole di business (RB-1 a RB-6) in quanto permette di strutturare una sequenza di controlli dove ciascun controllore può gestire la richiesta o passarla al prossimo nella catena, aggiungere o rimuovere regole senza modificare il codice cliente, gestire chiaramente la sequenza di validazione dal controllo disponibilità filamento alla verifica peso totale fino agli aggiornamenti automatici, e fornire errori specifici e appropriati nella catena di elaborazione.

### Diagramma del Pattern

```mermaid
flowchart TD
    User["User"] --> Save["Save Print"]
    Save --> Chain["PrintValidationChain"]
    Chain --> Rb2["Rb2Handler: RB-2 consumed <= residue"]

    Rb2 -- "FAIL" --> Error422["Error 422: consumed > residue"]
    Rb2 -- "PASS" --> Rb3["Rb3Handler: RB-3 sum consumed <= total"]

    Rb3 -- "FAIL" --> Error409["Error 409: total consumed > total spools"]
    Rb3 -- "PASS" --> Rb1["Rb1Handler: RB-1 auto-update residue"]

    Rb1 --> Rb4["Rb4Handler: RB-4 alarm threshold"]
    Rb4 --> Done["Salvataggio confermato in DB"]
```

### Flusso di Esempio
1. User tenta di salvare una stampa con peso consumato `50g` da una bobina con residuo `30g`
2. Handler2 verifica `50 <= 30` → **FAIL** → restituisce errore 422
3. Se la verifica RB-2 passa, la catena continua a Handler3
4. Se anche RB-3 passa, la catena arriva a Handler1 che aggiorna i campi della bobina
5. Infine, il salvataggio viene confermato in database

### Classi di Implementazione
| Classe | Ruolo | Package |
|--------|-------|---------|
| `PrintValidationChain` | Catena principale, coordina la sequenza handler | `com.printlab.validation.chain` |
| `Rb2Handler` | Verifica RB-2: peso consumato ≤ residuo disponibile | `com.printlab.validation.handler` |
| `Rb3Handler` | Verifica RB-3: somma pesi ≤ peso totale bobine associate | `com.printlab.validation.handler` |
| `Rb1Handler` | Esegue RB-1: aggiorna automaticamente `peso_residuo` e `peso_consumato_totale` | `com.printlab.validation.handler` |
| `Rb4Handler` | Verifica RB-4: controlla soglia allarme, emette evento Observer | `com.printlab.validation.handler` |
| `ValidationContext` | DTO che trasporta dati validazione (stampa, filamenti, pesi) tra handler | `com.printlab.validation` |
| `ValidationException` | Eccezione base con codice errore HTTP (422, 409) | `com.printlab.exception` |

---

## 2. Observer - Allerta Livello Basso Filamento con Refresh GUI

### Pattern Adottato
**Observer (Osservatore)**

### Perché è stato scelto
Il pattern Observer è stato scelto per l'allerta del basso livello delle bobine perché permette il decoupling tra il modello dati e la vista (JavaFX Controller/UI), notifiche automatiche quando lo stato di una bobina cambia (peso residuo scende sotto soglia), refresh grafico in tempo reale dell'interfaccia senza polling attivo, supporto per più osservatori (diversi componenti UI possono reagire allo stesso evento), e rispetto del requisito RF-12 e RF-13: notifiche visive quando residuo < soglia configurabile.

### Diagramma del Pattern

```mermaid
flowchart TD
    Filamento["Filamento (Subject)"] -- "cambio peso_residuo" --> ObsManager["ObservationManager"]
    ObsManager -- "notify()" --> CtrlS1["CtrlS1: Panoramica"]
    ObsManager -- "notify()" --> CtrlS2["CtrlS2: Stampe"]
    ObsManager -- "notify()" --> CtrlS3["CtrlS3: Dettaglio Bobine"]
```

### Flusso di Esempio
1. User salva una stampa che consuma `100g` da una bobina
2. Handler1 (dalla catena Chain of Responsibility) aggiorna il campo `residuo` nell'entità Filamento
3. `FilamentoObservable` rileva il cambiamento della proprietà `residuo`
4. `ObservationManager` notifica tutti gli osservatori registrati
5. `CtrlS1` aggiorna l'indicatore visivo: se `residuo < soglia_allarme` (default 100g) → mostra icona rossa; se `residuo < 30% * peso_originale` → giallo; altrimenti verde
6. `CtrlS2` aggiorna la tabella con i nuovi valori di residuo e percentuale
7. L'utente vede immediatamente il refresh dell'interfaccia con eventuali cambi di colore

### Classi di Implementazione
| Classe | Ruolo | Package |
|--------|-------|---------|
| `FilamentoObservable` | Subject: estende entità Filamento, notifica cambiamenti `peso_residuo`/`soglia_allarme` | `com.printlab.model.observable` |
| `ObservationManager` | Registry centrale: registra/deregistra osservatori, propaga notifiche | `com.printlab.observer` |
| `FilamentoObserver` | Interface: `onFilamentoChanged(FilamentoEvent event)` | `com.printlab.observer` |
| `CtrlS1_Panoramica` | Observer: aggiorna dashboard, indicatori stato bobine (rosso/giallo/verde) | `com.printlab.ui.controller` |
| `CtrlS2_Stampe` | Observer: refresh tabella stampe con nuovi residui/percentuali | `com.printlab.ui.controller` |
| `CtrlS3_DettaglioBobine` | Observer: aggiorna vista dettaglio, filtri, statistiche materiale | `com.printlab.ui.controller` |
| `FilamentoEvent` | Evento: contiene `Filamento`, campo modificato, vecchio/nuovo valore | `com.printlab.observer.event` |

---

## 3. Facade - Interfaccia Unica per le 3 UI

### Pattern Adottato
**Facade (Façade)**

### Perché è stato scelto
Il pattern Facade è stato scelto per far interagire tutte le UI delle 3 interfacce (S1 - Panoramica Generale, S2 - Aggiungi Stampa/Visualizza Stampe, S3 - Dettaglio Bobine con Filtri) con un'unica interfaccia semplificata perché: le 3 schermate hanno punti di accesso complessi al backend (servizi, repository, validazioni multiple), il pattern Facade fornisce una classe semplificata che nasconde la complessità del subsystem JavaFX + Spring Boot, rende il codice dei controller più pulito e manutenibile, centralizza le operazioni comuni (inizializzazione DB, caricamento dati, salvataggio stampe con validazione), e semplifica il test unitario delle operazioni comuni.

### Diagramma del Pattern

```mermaid
flowchart TD
    S1["S1Controller: Panoramica"] --> Client["PrintLabClient (Client Facade HTTP)"]
    S2["S2Controller: Stampe"] --> Client
    S3["S3Controller: Dettaglio Bobine"] --> Client
    Client -- "REST API (HTTP/JSON)" --> Rest["REST Controllers Spring Boot"]
    Rest --> Facade["PrintLabFacade (Backend Facade)"]
    Facade --> Backend["Service Layer + ValidationChain + Repository"]
```

### Metodi del Facade
| Metodo | Descrizione |
|--------|-------------|
| `inizializzaDatabase()` | Esegue POST `/inizializza` o equivalente logica locale |
| `caricaFilamenti()` | Restituisce l'elenco completo delle bobine dal backend |
| `salvaStampa(nome, bobineConPesi, esito)` | Validazione RB-2 e RB-3 tramite Chain of Responsibility, poi salvataggio |
| `eliminaBobina(id)` | Verifica convalida eliminazione (nessuna stampa recente > 30 giorni) |
| `cercaStampe(filtri)` | Filtraggio RF-10 per nome, esito, materiale, date |
| `getStatoSalute()` | Restituisce stato `/health` `{stato, record, llmConfigurato}` |
| `ottieniConsumoMateriale()` | Endpoint RB-5 `GET /consumo-materiale` |
| `ottieniPercentualeFilamento(id)` | Endpoint RB-6 `GET /filamenti/{id}/percentuale` |

### Flusso di Esempio (Salvataggio Stampa)
1. Su S2 l'utente compila il form e clicca "Salva Stampa"
2. `S2Controller` invoca in modo asincrono (`EsecutoreAsincrono`) `PrintLabClient.creaStampa(...)`, che esegue `POST /stampe`
3. `StampaController` delega a `PrintLabFacade.salvaStampa(...)`, che coordina: validazione tramite `ValidationChain` (RB-2, RB-3), salvataggio `Stampa3D` e `StampaFilamento`, aggiornamento automatico `peso_residuo` (RB-1) e notifica allarme (RB-4)
4. Il backend restituisce la stampa creata (`200 OK`) oppure l'errore specifico (`409` / `422`)
5. `S2Controller` ricarica i dati aggiornati tramite `PrintLabClient`, aggiorna gli indicatori Observer UI e mostra conferma o errore

### Classi di Implementazione
| Classe | Ruolo | Package |
|--------|-------|---------|
| `PrintLabClient` | Client Facade (HTTP/Gson): interfaccia unificata per i 3 controller JavaFX verso le API REST | `com.printlab.app` |
| `EsecutoreAsincrono` | Utility JavaFX (`Task`): esegue le chiamate di `PrintLabClient` fuori dal thread UI | `com.printlab.app` |
| `PrintLabFacade` | Backend Facade: interfaccia unificata per tutti i REST controller Spring Boot | `com.printlab.facade` |
| `FilamentoService` | Service: logica business filamenti (CRUD, inizializzazione, query) | `com.printlab.service` |
| `StampaService` | Service: logica business stampe (CRUD, filtri, validazione, diagnostica) | `com.printlab.service` |
| `FilamentoRepository` | Repository: accesso dati JPA per entità Filamento | `com.printlab.repository` |
| `StampaRepository` | Repository: accesso dati JPA per entità Stampa3D | `com.printlab.repository` |
| `StampaFilamentoRepository` | Repository: accesso dati JPA per entità associazione StampaFilamento | `com.printlab.repository` |
| `PrintValidationChain` | Chain of Responsibility: validazione RB-1→RB-6 (iniettata nel Facade) | `com.printlab.validation.chain` |
| `ObservationManager` | Observer registry: notifica UI su cambiamenti filamento (iniettato nel Facade) | `com.printlab.observer` |
| `LlmDiagnosisService` | Service: orchestra Generatore → Validatore → Revisione per `/api/diagnosis` | `com.printlab.service.llm` |

---

## 4. Reflection - Validazione e Revisione della Diagnosi LLM

### Pattern Adottato
**Reflection (Agentic Design Pattern)**

### Perché è stato scelto
Il pattern agentico **Reflection** (ciclo *Generatore → Valutatore/Critico → Revisione*) è stato scelto per l'endpoint `POST /api/diagnosis` (RF-5, RF-6, RF-14) perché la prima risposta di un LLM può essere sintatticamente incompleta, omettere campi obbligatori dello schema JSON atteso o proporre parametri fisicamente incoerenti con il materiale della bobina (es. temperature da ABS suggerite per una stampa in PLA). Valutare la risposta prima di inviarla al client e richiedere una revisione mirata garantisce output strutturati, affidabili e coerenti con il Criterio di Accettazione 5.3, gestendo un fallback amichevole in caso di fallimento (RF-7, Criterio 5.5).

### Diagramma del Pattern

```mermaid
flowchart TD
    Req["POST /api/diagnosis (stampaId + problema_comune)"] --> Gen["Generatore (LLM NVIDIA)"]
    Gen --> Val{"Validatore / Critico (schema JSON + coerenza materiale)"}
    Val -- "Valido" --> Save["Salva llm_diagnosis_json su Stampa3D"]
    Save --> Ok["Risposta JSON strutturata a S1"]
    Val -- "Non valido e tentativi < max" --> Revise["Invia feedback errori al Generatore"]
    Revise --> Gen
    Val -- "Tentativi esauriti / Errore API" --> Fallback["Risposta errore amichevole (RF-7)"]
```

### Flusso di Esempio
1. L'utente su S1 seleziona una stampa in **PLA**, sceglie `Warping` dal menu RF-14 e clicca "Genera diagnosi"
2. Il **Generatore** (LLM NVIDIA) produce una prima bozza JSON della diagnosi
3. Il **Validatore / Critico** controlla:
   - validità sintattica del JSON e presenza di tutti i campi richiesti (`problema`, `gravita`, `cause_possibili`, `soluzione`, `azioni_consigliate`, `parametri_raccomandati`);
   - coerenza di base dei parametri raccomandati con il materiale usato (es. temperatura ugello/piatto compatibile con il PLA)
4. Se rileva un difetto (es. campo mancante o temperatura fuori range) e il limite massimo di iterazioni (es. 1–2 tentativi) non è stato raggiunto, reinvia il feedback specifico al **Generatore** per correggere la risposta
5. Appena la risposta supera il controllo, il JSON viene salvato in `Stampa3D.llm_diagnosis_json` e mostrato nella colonna Diagnosi AI di S1; in caso contrario viene restituito il messaggio di fallback amichevole (RF-7)

### Classi di Implementazione
| Classe | Ruolo | Package |
|--------|-------|---------|
| `LlmDiagnosisService` | Orchestratore: coordina ciclo Generatore → Validatore → Revisione (max 2-3 iterazioni) | `com.printlab.service.llm` |
| `DiagnosisGenerator` | Generatore: chiama API NVIDIA LLM con prompt contestuale (stampa + problema + materiale) | `com.printlab.service.llm` |
| `DiagnosisValidator` | Validatore/Critico: verifica schema JSON + coerenza parametri vs materiale bobina | `com.printlab.service.llm` |
| `DiagnosisReflectionLoop` | Ciclo Reflection: gestisce iterazioni, feedback, tentativi massimi, fallback | `com.printlab.service.llm` |
| `DiagnosisRequest` | DTO input: `stampaId`, `problemaComune`, `materialeFilamento` | `com.printlab.dto.llm` |
| `DiagnosisResponse` | DTO output strutturato: `problema`, `gravita`, `causePossibili`, `soluzione`, `azioniConsigliate`, `parametriRaccomandati` | `com.printlab.dto.llm` |
| `DiagnosisFallback` | Fallback amichevole RF-7: messaggio errore localizzato quando LLM non configurato/fallisce | `com.printlab.service.llm` |
| `NvidiaLlmClient` | Client HTTP: chiamata API NVIDIA, gestione auth, timeout, retry | `com.printlab.client.llm` |

---

## 5. Summary dei Pattern Adottati

| Pattern | Area di Applicazione | Beneficio Principale |
|---------|---------------------|---------------------|
| **Chain of Responsibility** | Validazione regole RB-1 a RB-6 prima del salvataggio stampa | Validazione a catena con errori specifici (422, 409) e facile estendibilità |
| **Observer** | Cambiamenti `peso_residuo` nelle bobine | Refresh GUI automatico, decoupling modello-vista, notifiche in tempo reale |
| **Facade** | Interazione tra JavaFX UI (S1, S2, S3) e backend Spring | Unified interface, nasconde complessità, controller più puliti |
| **Reflection** | Diagnosi AI su `POST /api/diagnosis` (RF-5, RF-6, RF-14) | Output JSON valido e parametri coerenti col materiale tramite ciclo di verifica e revisione |

---

## 6. Diagramma Complessivo del Sistema

```mermaid
flowchart TD
    UI["Interfacce Utente JavaFX (S1, S2, S3)"] --> Controller["Controller JavaFX + Observer UI"]
    Controller --> Client["PrintLabClient (Client Facade HTTP)"]
    Client -- "REST API" --> Facade["PrintLabFacade (Backend Facade)"]
    Facade --> Servizi["Servizi Spring Boot (Chain of Responsibility + Reflection LLM)"]
    Servizi --> Modello["Modello Dati (MySQL)"]
```
