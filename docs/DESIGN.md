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
| `Rb4Handler` | Verifica RB-4: controlla soglia allarme e registra gli id sotto soglia nel contesto | `com.printlab.validation.handler` |
| `ValidationContext` | DTO che trasporta dati validazione (stampa, filamenti, pesi, allarmi RB-4) tra handler | `com.printlab.validation.context` |
| `ValidationException` | Eccezione base con codice errore HTTP (422, 409) | `com.printlab.validation.exception` |

---

## 2. Observer - Allerta Livello Basso Filamento con Refresh GUI (Lato Client)

### Pattern Adottato
**Observer (Osservatore)**

### Perché è stato scelto
Il pattern Observer è stato scelto sul **lato client JavaFX (`app`)** per gestire gli indicatori di allerta del basso livello delle bobine senza accoppiare direttamente le schermate tra loro e mantenendo la separazione client-server (il backend Spring Boot e il client JavaFX girano in due JVM distinte e comunicano esclusivamente via REST/HTTP JSON). Il pattern permette:
- decoupling tra i dati delle bobine caricati via REST (`com.printlab.app.model.Filamento`) e lo stato visivo degli indicatori UI;
- notifiche strutturate tramite `ObservationManager` verso osservatori globali (`CtrlS1_Panoramica`, `CtrlS2_Stampe`) e per-filamento (`CtrlS3_DettaglioBobine`);
- calcolo centralizzato degli indicatori visivi previsti da RF-12, RF-13 e RB-4 (rosso < soglia allarme, giallo < 30% del peso originale, verde altrimenti).

### Diagramma del Pattern

```mermaid
flowchart TD
    Client["PrintLabClient (dati JSON da REST)"] --> Model["Filamento (DTO client-side)"]
    Model -- "FilamentoEvent (cambio residuo / soglia)" --> ObsManager["ObservationManager (client-side)"]
    ObsManager -- "aggiorna()" --> CtrlS1["CtrlS1_Panoramica (globale)"]
    ObsManager -- "aggiorna()" --> CtrlS2["CtrlS2_Stampe (globale)"]
    ObsManager -- "aggiorna()" --> CtrlS3["CtrlS3_DettaglioBobine (per-filamento)"]
```

### Flusso di Esempio
1. L'utente registra una stampa o modifica una bobina; il backend aggiorna `peso_residuo` (RB-1) e verifica la soglia di allarme (RB-4)
2. Il client JavaFX riceve i dati aggiornati tramite `PrintLabClient` (`GET /filamenti`) come DTO `com.printlab.app.model.Filamento`
3. I controller registrano/aggiornano le bobine locali e notificano eventuali `FilamentoEvent` attraverso `ObservationManager` (singleton client-side)
4. `CtrlS1_Panoramica` calcola lo `StatoIndicatore`: `ROSSO` se `peso_residuo < soglia_allarme` (default 100g), `GIALLO` se `peso_residuo < 30% * peso_originale`, `VERDE` altrimenti
5. L'interfaccia aggiorna i pallini colorati e le progress bar delle bobine in S1/S3

### Classi di Implementazione
| Classe | Ruolo | Package |
|--------|-------|---------|
| `Filamento` | Modello DTO client-side (senza JPA) con `isSottoSogliaAllarme()` e `isSottoTrentaPercento()` | `com.printlab.app.model` |
| `ObservationManager` | Registry centrale client-side (singleton thread-safe): registra/deregistra osservatori e propaga eventi | `com.printlab.app.observer` |
| `FilamentoObserver` | Interfaccia funzionale: `aggiorna(FilamentoEvent evento)` | `com.printlab.app.observer` |
| `FilamentoEvent` | Evento: contiene id/nome filamento, `TipoModifica`, campo modificato, vecchio/nuovo valore | `com.printlab.app.observer` |
| `CtrlS1_Panoramica` | Observer globale: mantiene gli stati indicatore delle bobine per la panoramica S1 | `com.printlab.ui.controller` |
| `CtrlS2_Stampe` | Observer globale: mantiene gli stati indicatore delle bobine per la vista stampe S2 | `com.printlab.ui.controller` |
| `CtrlS3_DettaglioBobine` | Observer per-filamento: aggiorna lo stato indicatore della singola bobina in S3 | `com.printlab.ui.controller` |
| `StatoIndicatore` | Enum stati visivi (`ROSSO`, `GIALLO`, `VERDE`) | `com.printlab.ui.controller` |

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
3. `StampaController` delega a `PrintLabFacade.salvaStampa(...)`, che coordina: validazione tramite `ValidationChain` (RB-2, RB-3), salvataggio `Stampa3D` e `StampaFilamento`, aggiornamento automatico `peso_residuo` (RB-1) e rilevazione bobine sotto soglia (RB-4)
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
| `ObservationManager` | Observer registry client-side: gestisce le notifiche verso i controller UI | `com.printlab.app.observer` |
| `LlmDiagnosisService` | Service: orchestra Generatore → Validatore → Revisione per `/api/diagnosis` | `com.printlab.llm` |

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
| `LlmDiagnosisService` | Orchestratore: coordina ciclo Generatore → Validatore → Revisione (max 3 iterazioni) | `com.printlab.llm` |
| `DiagnosisGenerator` | Generatore: chiama API NVIDIA LLM con prompt contestuale (stampa + problema + materiale) | `com.printlab.llm` |
| `DiagnosisValidator` | Validatore/Critico: verifica schema JSON + coerenza parametri vs materiale bobina | `com.printlab.llm` |
| `DiagnosisReflectionLoop` | Ciclo Reflection: gestisce iterazioni, feedback, tentativi massimi, fallback | `com.printlab.llm` |
| `DiagnosisRequest` | DTO input: `stampaId`, `problemaComune`, `materialeFilamento` | `com.printlab.llm.dto` |
| `DiagnosisResponse` | DTO output strutturato: `problema`, `gravita`, `causePossibili`, `soluzione`, `azioniConsigliate`, `parametriRaccomandati` | `com.printlab.llm.dto` |
| `DiagnosisFallback` | Fallback amichevole RF-7: messaggio errore localizzato quando LLM non configurato/fallisce | `com.printlab.llm` |
| `NvidiaLlmClient` | Client HTTP: chiamata API NVIDIA, gestione auth, timeout, retry | `com.printlab.llm.client` |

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
