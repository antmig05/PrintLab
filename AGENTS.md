# AGENTS.md: Contexto e Istruzioni per Agenti su PrintLab

## Panoramica Progetto

Questo progetto consiste nella costruzione di un'applicazione **JavaFX** con un backend **Spring Boot** per la gestione di bobine di filamento per stampa 3D e il tracciamento delle stampe. L'applicazione funziona con un database **MySQL locale** e un singolo utente, senza funzionalità di autenticazione o ruoli multipli.

## Stato Attuale

- **Data di creazione**: 17 dicembre 2026
- **Progetto**: 3D Printing Filament & Print Management Application
- **File principali**:
  - `docs/SPEC.md` - Specifiche complete del progetto (246 righe)
  - `docs/MODELLO_DATI.md` - Modello dati completo (soddisfa RF1-RF16 e RB1-RB6)
  - `docs/API.md` - Documentazione completa endpoint REST (587 righe, 8 sezioni)
  - `docs/DESIGN.md` - Design patterns architetturali (Chain of Responsibility, Observer, Facade, Reflection)
  - `AGENTS.md` - Questo file di contesto per gli agenti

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
- `/health` → `{stato, record:{bobine, stampe}, llmConfigurato}`
- `/inizializza` → `{record:{bobine, stampe}}`
- `/api/diagnosis` → JSON diagnosi o `{errore: "messaggio amichevole"}`
- `/consumo-materiale` → Array per materiale con consumo_totale, peso_totale_originale, residuo_totale
- `/filamenti/{id}/percentuale` → `{id, nome, peso_originale, peso_residuo, peso_consumato, percentuale_utilizzo, calcolo_coerente}`

### Design Patterns Architetturali (DESIGN.md)

Il file `docs/DESIGN.md` documenta 4 pattern principali adottati per risolvere problemi architetturali specifici:

1. **Chain of Responsibility** - Validazione regole business RB-1→RB-6 prima salvataggio stampa
   - Handler sequenziali: RB-2 (peso ≤ residuo) → RB-3 (somma ≤ totale) → RB-1 (aggiorna residuo) → RB-4 (allarme soglia)
   - Restituisce errori specifici: 422 (RB-2), 409 (RB-3)

2. **Observer** - Allerta livello basso filamento con refresh GUI automatico
   - `FilamentoObservable` rileva cambiamenti `peso_residuo` → `ObservationManager` notifica 3 controller UI (S1, S2, S3)
   - Indicatori visivi: rosso (< soglia), giallo (< 30% originale), verde (ok)

3. **Facade** - Interfaccia unica per 3 UI JavaFX (S1 Panoramica, S2 Stampe, S3 Dettaglio Bobine)
   - `PrintLabFacade` nasconde complessità backend: inizializzazione, caricamento dati, salvataggio con validazione, filtraggio, health check, consumo materiale, percentuale filamento

4. **Reflection (Agentic)** - Validazione e revisione diagnosi LLM su `POST /api/diagnosis`
   - Ciclo Generatore (LLM NVIDIA) → Validatore/Critico (schema JSON + coerenza materiale) → Revisione mirata → Salvataggio o fallback amichevole
   - Garantisce output strutturato valido e parametri coerenti col materiale (es. temperature PLA vs ABS)

### Endpoint API Importanti:
- **GET /health** (RF-16): `{stato, record:{bobine, stampe}, llmConfigurato}`
- **POST /inizializza** (RF-15): Popola/rea-popola database da file JSON → `{record:{bobine, stampe}}`
- **POST /api/diagnosis** (RF-6): Diagnosi LLM NVIDIA → JSON strutturato o errore amichevole
- **GET /stampe** (RF-10): Con filtri opzionali (nome, esito, materiale, data_inizio, data_fine)
- **POST /stampe** (RF-3): Validazione RB-2 (422) e RB-3 (409)
- **GET /consumo-materiale** (RB-5): Consumo cumulativo per materiale
- **GET /filamenti/{id}/percentuale** (RB-6): Percentuale utilizzo bobina + `calcolo_coerente`

## Linee Guida per gli Agenti

### Quando si lavora su questo progetto:

1. **Rispettare il modello dati**: Tutte le modifiche al database schema o alle entità Java devono allinearsi con `docs/MODELLO_DATI.md`

2. **Mantenere le due modalità di inizializzazione**: Qualsiasi modifica al codice di inizializzazione deve preservare la distinzione tra:
   - Inizializzazione all'avvio (solo se DB vuoto)
   - Bottone manuale (sempre cancella e ricarica)

3. **Validazione business rules**: Tutte le regole RB1-RB6 devono essere implementate nel backend Spring Boot:
   - Controllo disponibilità filamento prima del salvataggio stampa
   - Aggiornamento automatico peso residuo bobina
   - Allarme livello basso filtrante
   - Ecc.

4. **Endpoint API consistency**: Gli endpoint devono restituire i formati specificati:
   - `/health` → `{stato, record:{bobine, stampe}, llmConfigurato}`
   - `/inizializza` → `{record:{bobine, stampe}}`
   - `/api/diagnosis` → JSON strutturato o messaggio errore amichevole

5. **Mantenere la relazione entità**: L'entità `StampaFilamento` deve rimanere come ponte tra `Filamento` e `Stampa3D` per supportare:
   - Stampe con più materiali/bobine contemporaneamente
   - Tracciamento peso consumato per ciascuna combinazione
   - Calcolo statistiche per materiale (RB-5)

### Struttura File Importante:

```
PrintLab/
├── docs/
│   ├── SPEC.md          # Specifiche complete (non modificare)
│   ├── MODELLO_DATI.md  # Modello dati (soddisfa RF1-RF16, RB1-RB6)
│   ├── API.md           # Documentazione completa endpoint REST
│   └── DESIGN.md        # Design patterns architetturali
├── AGENTS.md            # Questo contesto per agenti
├── src/                 # Codice sorgente Java/JavaFX
├── data/                # File dati iniziali (initial-data.json)
└── ...                  # Altri file progetto
```

### Segnali di Attenzione (Cosa Evitare):

- **Non sovrascrivere i dati utente**: L'inizializzazione all'avvio deve controllare se il DB ha dati esistenti prima di popolare
- **Non rimuovere l'entità StampaFilamento**: È essenziale per la relazione molti-a-molti tra stampe e filamenti con peso specifico
- **Non dimenticare le convalenze RB-2**: Impedire il salvataggio stampa se peso consumato > residuo bobina
- **Non ignorare l'enum problema_comune**: Deve contenere esattamente gli **8 valori** specificati RF-14 (Warping, Stringing, Ritiro, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle) — **diverso da esito** (9 valori)

### Bisogni Futuri (da monitorare):

- Implementazione interfaccia JavaFX (S1, S2, S3 come descritte in SPEC)
- Integrazione LLM NVIDIA per endpoint `/api/diagnosis`
- Connessione database MySQL con configurazione corretta
- Creazione file `data/initial-data.json` con dati di esempio
- Implementazione delle schermate descritte in SPEC sezione 4

## Modifica Recenti

- **MODELLO_DATI.md** creato con modello dati completo che soddisfa tutti i requisiti RF1-RF16 e RB1-RB6
- **API.md** creato con documentazione completa 8 sezioni: health, inizializza, diagnosis, filamenti CRUD, stampe CRUD, RB-5 consumo-materiale, RB-6 percentuale, codici errore, esempi curl
- **DESIGN.md** creato con 4 design patterns: Chain of Responsibility (validazione RB), Observer (allerta basso livello + refresh GUI), Facade (interfaccia unica 3 UI), Reflection (validazione LLM con ciclo revisione)
- Aggiunta distinzione chiara tra inizializzazione automatica all'avvio vs bottone manuale "Inizializza DB"
- Modellazione relazione molti-a-molti tramite entità di associazione StampaFilamento
- **Fix coerenza**: `problema_comune` come ENUM 8 valori RF-14 (diverso da `esito` 9 valori)
- **Fix API.md**: typo `calcolo_coerente`, unificato `GET /stampe` con filtri opzionali
- **Aggiornato AGENTS.md** con enum distinti, endpoint RB-5/RB-6, codici errore completi, documentazione API.md e DESIGN.md

Gli agenti sono incoraggiati a leggere prima `docs/SPEC.md` per comprendere appieno i requisiti prima di apportare modifiche al codice o al modello dati.
