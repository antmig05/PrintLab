# AGENTS.md: Contexto e Istruzioni per Agenti su PrintLab

## Panoramica Progetto

Questo progetto consiste nella costruzione di un'applicazione **JavaFX** con un backend **Spring Boot** per la gestione di bobine di filamento per stampa 3D e il tracciamento delle stampe. L'applicazione funziona con un database **MySQL locale** e un singolo utente, senza funzionalità di autenticazione o ruoli multipli.

## Stato Attuale

- **Data di creazione**: 17 dicembre 2026
- **Progetto**: 3D Printing Filament & Print Management Application
- **File principali**:
  - `docs/SPEC.md` - Specifiche complete del progetto (246 righe)
  - `docs/MODELLO_DATI.md` - Modello dati creato di recente (in fase di sviluppo)
  - `AGENTS.md` - Questo file di contesto per gli agenti (in fase di setup)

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

- **Avvio automatico**: Se database vuoto → popolato da `data/initial-data.json`; se database ha dati → **lasciato invariato** (protegge personalizzazioni)
- **Bottone manuale "Inizializza DB"**: Cancella tutti i dati e ricarica dal file JSON (permette reset completo)
- Questa distinzione riflette le specifiche RF-15 e Scenario 3.4 del SPEC

### Endpoint API Importanti:

È stato creato un file di documentazione completa degli endpoint in `docs/API.md`, che include:
- Tutti i metodi REST con metodo e percorso
- Formati JSON di richiesta e risposta
- Codici di errore per ciascun endpoint (200, 400, 404, 409, 422, 500)
- Esempi di invocazione con curl
- Endpoint per RB-5: `GET /consumo-materiale`
- Endpoint per RB-6: `GET /filamenti/{id}/percentuale` (campo `calcolo_coerente`)

Principali endpoint:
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
│   ├── SPEC.md          # Specifications complete (non modificare)
│   └── MODELLO_DATI.md  # Data model (può evolvere con il progetto)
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
- Aggiunta distinzione chiara tra inizializzazione automatica all'avvio vs bottone manuale "Inizializza DB"
- Modellazione relazione molti-a-molti tramite entità di associazione StampaFilamento
- **Fix coerenza**: `problema_comune` come ENUM 8 valori RF-14 (diverso da `esito` 9 valori)
- **Fix API.md**: typo `calcolo_coerente`, unificato `GET /stampe` con filtri opzionali
- **Aggiornato AGENTS.md** con enum distinti, endpoint RB-5/RB-6, codici errore completi

Gli agenti sono incoraggiati a leggere prima `docs/SPEC.md` per comprendere appieno i requisiti prima di apportare modifiche al codice o al modello dati.
