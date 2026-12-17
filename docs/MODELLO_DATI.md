# Modello Dati: 3D Printing Filament & Print Management Application

## 1. Panoramica del Dominio

Il modello dati supporta un'applicazione JavaFX + Spring Boot per la gestione di bobine di filamento per stampa 3D e il tracciamento delle stampe. Il modello deve garantire l'integrità dei dati secondo le Regole di Business (RB1-RB6) e soddisfare tutti i Requisiti Funzionali (RF1-RF16) specificati.

Entità chiave:
- **Filamento**: rappresenta una bobina di materiale consumabile.
- **Stampa3D**: rappresenta un lavoro di stampa effettuato.
- **StampaFilamento**: entità di associazione many-to-many che lega stampe e filamenti, registrando il peso consumato per ciascuna combinazione.

La relazione principale è Filamento → StampaFilamento → Stampa3D (uno a molti tramite l'entità di associazione), che consente a una stampa di utilizzare più bobine contemporaneamente, e a una bobina di essere usata in più stampe.

---

## 2. Entità del Modello

### 2.1. Entità: Filamento (Bobina di Filamento)

Questa entità memorizza le informazioni su ciascuna bobina di filamento presente nel magazzino dell'utente.

| Campo | Tipo | Descrizione | Vincoli |
|-------|------|-------------|---------|
| `id` | `INT` (PK) | Identificativo univoco della bobina. | `NOT NULL`, `AUTO_INCREMENT` |
| `nome` | `VARCHAR(100)` | Nome dato all'utente (es. "PLA Bobina 1"). | `NOT NULL`, `UNIQUE` |
| `marca` | `VARCHAR(50)` | Marchio del produttore (es. "Hatchbox, eSun, Sunlu"). | `NOT NULL` |
| `colore` | `VARCHAR(30)` | Colore del filamento (es. "Rosso, Blu, Naturale"). | `NOT NULL` |
| `materiale` | `ENUM('PLA', 'ABS', 'PETG', 'TPU', 'PVA', 'Other') | Tipo di materiale del filamento. | `NOT NULL` |
| `peso_originale` | `DECIMAL(10,2)` | Peso totale della bobina al momento dell'acquisto (in grammi). | `> 0` |
| `peso_residuo` | `DECIMAL(10,2)` | Peso attualmente residuo nella bobina. | `>= 0`, `<= peso_originale` |
| `peso_consumato_totale` | `DECIMAL(10,2)` | Somma cumulativa di tutto il filamento consumato da tutte le stampe. | `>= 0`, `<= peso_originale` |
| `percentuale_utilizzo` | `DECIMAL(5,2)` | Percentuale di utilizzo calcolata `(peso_consumato_totale / peso_originale) * 100`. | `>= 0`, `<= 100` |
| `soglia_allarme` | `DECIMAL(10,2)` | Soglia configurabile per l'allerta basso livello (default: 100g). | `>= 0` |
| `data_creazione` | `DATETIME` | Data e ora in cui la bobina è stata registrata. | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP` |
| `ultima_modifica` | `DATETIME` | Data e ora dell'ultima modifica al record. | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` |

**Vincoli chiave:**
- `peso_residuo <= peso_originale` (non è possibile avere residuo maggiore del peso originale)
- `peso_consumato_totale = peso_originale - peso_residuo` (calcolo derivato, ma memorizzato per performance)
- `materiale` deve essere uno dei valori validi dell'enum

---

### 2.2. Entità: Stampa3D (Stampa 3D)

Questa entità registra ciascun lavoro di stampa 3D effettuato, con l'esito e il riferimento ai filamenti utilizzati.

| Campo | Tipo | Descrizione | Vincoli |
|-------|------|-------------|---------|
| `id` | `INT` (PK) | Identificativo univoco della stampa. | `NOT NULL`, `AUTO_INCREMENT` |
| `nome` | `VARCHAR(100)` | Nome dato all'utente alla stampa (es. "Miniatura Test Bench"). | `NOT NULL` |
| `esito` | `ENUM('Successo', 'Fallimento', 'Ritiro', 'Warping', 'Ostruzione', 'Delaminazione', 'Ponteggio fallito', 'Arricciamento (Curling)', 'Piccole bolle') | Risultato principale della stampa. | `NOT NULL` |
| `descrizione` | `TEXT` | Descrizione libera degli eventuali difetti o osservazioni. | `NULLABLE` |
| `data_creazione` | `DATETIME` | Data e ora in cui la stampa è stata registrata. | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP` |
| `problema_comune` | `VARCHAR(50)` | Problema selezionato dal menu a tendina RF-14 (usato per la diagnosi LLM). | `NULLABLE` |
| `llm_diagnosis_json` | `JSON` | Oggetto JSON strutturato ricevuto dal LLM al termine della diagnosi. | `NULLABLE` |
| `consumo_totale_filamento` | `DECIMAL(10,2)` | Peso totale di filamento consumato per questa stampa (somma dei pesi delle associazioni). | `>= 0` |

**Vincoli chiave:**
- `esito` deve essere uno dei valori validi dell'enum (i 9 valori elencati RF-14)
- `problema_comune` opzionale, usato quando l'utente seleziona un problema dal menu a tendina per la diagnosi
- `llm_diagnosis_json` memorizza la risposta strutturata del LLM (campo opzionale, NULL se nessuna diagnosi ancora eseguita)

---

### 2.3. Entità: StampaFilamento (Associazione Stampa-Filamento)

Entità di associazione che lega una stampa a una o più bobine, registrando il peso consumato da ciascuna bobina per quella specifica stampa. Questa entità realizza la relazione many-to-many tra Stampa3D e Filamento con il peso specifico per ciascuna coppia.

| Campo | Tipo | Descrizione | Vincoli |
|-------|------|-------------|---------|
| `id` | `INT` (PK) | Identificativo univoco dell'associazione. | `NOT NULL`, `AUTO_INCREMENT` |
| `id_stampa` | `INT` (FK) | Riferimento alla stampa associata. | `NOT NULL`, `FK → Stampa3D.id` |
| `id_filamento` | `INT` (FK) | Riferimento alla bobina di filamento utilizzata. | `NOT NULL`, `FK → Filamento.id` |
| `peso_consumato` | `DECIMAL(10,2)` | Peso di filamento consumato da questa bobina per questa stampa (in grammi). | `> 0`, `<= peso_residuo_allora_della_bobina` |
| `data_assegnazione` | `DATETIME` | Data in cui il consumo è stato registrato. | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP` |

**Vincoli chiave:**
- `Peso unico per stampa-filatura`: non possono esistere due record con stessa combinazione `id_stampa` + `id_filamento` (una bobina può essere registrata una sola volta per consumo per una data stampa, ma può apparire in stampe diverse)
- `peso_consumato <= peso_residuo_allora_della_bobina` (validata al momento del salvataggio RB-2: non si può consumare più filamento di quanto disponibile)
- **Regola RB-3**: La somma di tutti i `peso_consumato` per uno stesso `id_stampa` deve essere `<=` del peso totale originale delle bobine associate. Questa validazione viene eseguita dal backend al momento del salvataggio.

**Indici consigliati:**
- `KEY idx_stampa (`id_stampa`)`
- `KEY idx_filamento (`id_filamento`)`
- `KEY idx_stampa_filatura (`id_stampa`, `id_filamento`)`

---

## 3. Relazioni tra Entità

### 3.1. Diagramma Concettuale

```
       +----------------+      +------------------+
       |   Filamento    |      |   Stampa3D       |
       +----------------+      +------------------+
       | id (PK)        |      | id (PK)          |
       | nome           |      | nome             |
       | peso_residuo   |<------>| problema_comune  |
       | ...            |      | llm_diagnosis_json|
       +----------------+      +------------------+
                |                         |
                | 1:n                   | 1:n
                v                         v
       +------------------+
       | StampaFilamento  |
       +------------------+
       | id (PK)          |
       | id_stampa (FK)   |
       | id_filamento (FK)|
       | peso_consumato   |
       +------------------+
```

### 3.2. Descrizione Dettagliata delle Relazioni

#### Relazione 1: Filamento → StampaFilamento (Uno-a-Molti)
- **Descrizione**: Una bobina di filamento può essere utilizzata molte stampe diverse nel tempo. Ogni utilizzo registra quanti grammi sono stati consumati da quella specifica bobina per quella specifica stampa.
- **Forza**: `1` Filamento può avere molti `StampaFilamento` (associazioni a diverse stampe).
- **Cascata**: Quando una bobina viene eliminata (RF-9), il sistema deve prima verificare che non esistano stampe associate nelle ultime 30 giorni (business rule implicita nell'RF-9). Se si può eliminare, le associazioni `StampaFilamento` riferite devono essere pulite o i relativi `peso_residuo` delle bobine devono essere ripristinati.

#### Relazione 2: Stampa3D → StampaFilamento (Uno-a-Molti)
- **Descrizione**: Una stampa 3D può utilizzare una o più bobine contemporaneamente (RF-3). L'entità `StampaFilamento` cattura quale bobina è stata usata e quanti grammi sono stati consumati da ciascuna.
- **Forza**: `1` Stampa3D può avere molti `StampaFilamento` (una per ciascuna bobina usata).
- **Esempio**: Una stampa "Miniatura Test" usa 50g da bobina PLA rossa e 20g da bobina TPU nera → due record `StampaFilamento` con lo stesso `id_stampa` ma `id_filamento` diversi.

#### Relazione 3: Vincolo di Integrità (Regola RB-3)
- **Descrizione**: Al momento del salvataggio di una stampa (RF-3, RB-3), il backend deve verificare che:
  ```
  Somma(peso_consumato per tutte le bobine di questa stampa) <= Somma(peso_originale delle bobine associate)
  ```
- Se il vincolo non è soddisfatto, il salvataggio viene rifiutato e viene mostrato un messaggio di errore (RB-3).

---

## 4. Vincoli Aggiuntivi e Regole di Business

Oltre ai vincoli di integrità del database, il modello deve rispettare le seguenti regole calcolate a runtime:

### 4.1. Calcolo Automatico del Peso Residuo (RB-1)
- Quando un nuovo record `StampaFilamento` viene inserito (o aggiornato), il sistema deve:
  - Sottrarre `peso_consumato` dal `peso_residuo` della bobina `Filamento` corrispondente.
  - Aggiornare `peso_consumato_totale` e `percentuale_utilizzo` della bobina.
- Formula: `nuovo_peso_residuo = peso_residuo_old - peso_consumato_nuovo`
- Formula: `nuovo_peso_consumato_totale = peso_consumato_totale_old + peso_consumato_nuovo`
- Formula: `nuova_percentuale = (nuovo_peso_consumato_totale / peso_originale) * 100`

### 4.2. Controllo Disponibilità Filamento (RB-2)
- Prima di salvare una nuova stampa, il sistema deve verificare per ciascuna bobina selezionata:
  ```
  peso_consumato_richiesto <= peso_residuo_attuale_della_bobina
  ```
- Se il controllo fallisce, il salvataggio viene bloccato e viene mostrato l'errore: "Peso consumato eccede il residuo disponibile nella bobina".

### 4.3. Allerta Basso Livello (RB-4)
- Il sistema deve valutare ad ogni visualizzazione dell'elenco bobine (S1, S3):
  ```
  se peso_residuo < soglia_allarme (default 100g) → evidenziazione rossa/icona avviso
  altrimenti se peso_residuo < 30% * peso_originale → giallo
  altrimenti → verde
  ```
- Questo calcolo usa i campi `peso_residuo` e `peso_originale` della entità `Filamento`.

### 4.4. Tracciamento Consumo per Materiale (RB-5)
- Il sistema deve essere in grado di generare report che raggruppano il consumo totale per `materiale`.
- Query esempio:
  ```sql
  SELECT f.materiale,
         SUM(sf.peso_consumato) as consumo_totale,
         SUM(f.peso_originale) as peso_totale_originale,
         SUM(f.peso_originale) - SUM(sf.peso_consumato) as residuo_totale
  FROM Filamento f
  JOIN StampaFilamento sf ON f.id = sf.id_filamento
  JOIN Stampa3D s ON sf.id_stampa = s.id
  GROUP BY f.materiale;
  ```

### 4.5. Calcolo Percentuale Utilizzo per Bobina (RB-6)
- Per ciascuna bobina, i campi `peso_consumato_totale` e `percentuale_utilizzo` sono derivati ma devono essere sempre coerenti con:
  ```
  peso_consumato_totale = peso_originale - peso_residuo
  percentuale_utilizzo = (peso_consumato_totale / peso_originale) * 100
  ```
- Questi valori vengono aggiornati automaticamente tramite trigger del database o logica di servizio al momento della modifica delle stampe.

---

## 5. Esempi di Inizializzazione Dati (RF-15)

L'endpoint `POST /inizializza` deve popolare il database con dati di partenza letti da un file JSON class-path `data/initial-data.json`. Il formato atteso è:

```json
{
  "filamenti": [
    {
      "nome": "PLA Naturale 1kg",
      "marca": "Hatchbox",
      "colore": "Naturale",
      "materiale": "PLA",
      "peso_originale": 1000,
      "soglia_allarme": 100
    },
    {
      "nome": "ABS Blu",
      "marca": "eSun",
      "colore": "Blu",
      "materiale": "ABS",
      "peso_originale": 750,
      "soglia_allarme": 50
    }
  ],
  "stampe": [
    {
      "nome": "Test Bench v1",
      "esito": "Successo",
      "filamenti": [
        {"id_filamento": 1, "peso_consumato": 150},
        {"id_filamento": 2, "peso_consumato": 100}
      ]
    },
    {
      "nome": "Modello Dente",
      "esito": "Warping",
      "filamenti": [
        {"id_filamento": 1, "peso_consumato": 80}
      ]
    }
  ]
}
```

**Comportamento di inizializzazione:**

Il sistema supporta due distinte modalità di inizializzazione, ciascuna con un comportamento specifico:

**1. Inizializzazione automatica all'avvio del servizio**
- Descrizione: Al primo avvio del servizio Spring Boot, se il database MySQL è vuoto (non contiene record nella tabella `Filamento`), il sistema popola automaticamente il database con i dati di esempio presenti nel file `data/initial-data.json`.
- Condizione di attivazione: Database vuoto (nessun record in `Filamento`).
- Azioni eseguite:
  - Vengono inseriti i filamenti di esempio (con marca, colore, materiale, peso, nome).
  - Vengono inserite le stampe di esempio collegate alle bobine specificate con i relativi pesi di consumo e esiti.
  - I campi `peso_residuo` delle bobine vengono impostati in base ai consumi delle stampe di esempio.
  - Vengono calcolati `peso_consumato_totale` e `percentuale_utilizzo` per ciascuna bobina.
- Comportamento se il database contiene già dati: l'inizializzazione viene **lasciata invariata** - i dati esistenti non vengono sovrascritti, proteggendo le personalizzazioni e il lavoro svolto dall'utente. Questo corrisponde al requisito SPEC "se pieno non fa nulla".
- Risultato: L'utente vede i dati di esempio nell'elenco bobine e nell'elenco stampe pronto all'uso sin dall'avvio.

**2. Inizializzazione manuale tramite bottone "Inizializza DB"**
- Descrizione: L'utente può fare clic sul pulsante "Inizializza DB" presente nella schermata S1 – Panoramica Generale in qualsiasi momento per resettare il database.
- Condizione di attivazione: Utente esplicito che clicca sul bottone (indipendentemente dallo stato attuale del database).
- Azioni eseguite:
  - Vengono **cancellati tutti i dati presenti** nel database (tutte le tabelle: `Filamento`, `Stampa3D`, `StampaFilamento`).
  - Vengono letti i dati dal file `data/initial-data.json` presenti nel classpath.
  - Vengono inseriti nuovamente i filamenti di esempio, le stampe di esempio e le relative associazioni.
  - I pesi residui delle bobine vengono reimpostati secondo i consumi delle stampe di esempio.
  - Viene reimpostato `peso_consumato_totale` e `percentuale_utilizzo` per ciascuna bobina.
- Comportamento: Questa operazione sovrascrive completamente qualsiasi dato esistente, permettendo all'utente di tornare allo stato iniziale di esempio in qualsiasi momento. Questo corrisponde al requisito SPEC "Se il database non esiste viene creato, altrimenti vengono cancellati tutti i dati e sovrascritti" (Scenario 3.4, Event 4) e il criterio di accettazione 5.10.
- Risultato: L'utente vede un messaggio di conferma "Database inizializzato con successo con X bobine e Y stampe di esempio" e i dati di esempio sono nuovamente disponibili nell'applicazione.

**Nota sulla distinzione:**
- L'inizializzazione all'avvio protegge i dati utente esistenti (non li sovrascrive se il database è già stato popolato).
- Il bottone "Inizializza DB" permette un reset completo quando l'utente desidera rimuovere tutti i dati e ricominciare da zero.
- Entrambe le modalità leggono dallo stesso file `data/initial-data.json` e popolano il database con lo stesso numero e tipo di dati di esempio (bobine con marca, colore, materiale, peso, nome; stampe di esempio collegate a quelle bobine con pesi ed esiti vari).

---

## 6. Endpoint API Relativi al Modello

### 6.1. GET /health
Restituisce lo stato del servizio e informazioni sul modello dati:

```json
{
  "stato": "ok",
  "record": {
    "bobine": 5,
    "stampe": 12
  },
  "llmConfigurato": true/false
}
```
- Verifica che la chiave API NVIDIA sia definita e non vuota nel file di configurazione.
- Restituisce sempre `200 OK`, anche se la chiave API manca o è vuota (ma `llmConfigurato` sarà `false`).

### 6.2. POST /inizializza
Popola il database con dati di partenza da `data/initial-data.json`:
- Crea le bobine filamento specificate.
- Crea le stampe di esempio con le loro associazioni filamento-peso.
- Aggiorna i pesi residui delle bobine di conseguenza.
- Restituisce il conteggio dei record inseriti.

### 6.3. POST /api/diagnosis
Accetta l'ID di una stampa e il problema comune selezionato, chiama l'LLM NVIDIA e restituisce un JSON strutturato:

**Request:**
```json
{
  "id_stampa": 3,
  "problema_comune": "Warping"
}
```

**Response (esempio):**
```json
{
  "problema": "Warping",
  "gravita": "Alta",
  "cause_possible": ["Piattaforma non livellata, temperatura eccessiva, adesione insufficiente"],
  "soluzione": "Livellare la piattaforma, utilizzare un adesivo (spray stick, kapton), ridurre la temperatura della prima ripresa",
  "azioni_consigliate": ["Livellare il letto prima di ogni stampa, aumentare l'adesione con una brim", "Ridurre la temperatura di stampa del 5-10°C"],
  "parametri_raccomandati": {"temperatura": 200, "velocità_ripresa": 30, "adesione": "brim a 10mm"}
}
```

Se l'LLM non è configurato o l'API fallisce, la risposta deve contenere un campo `errore` descrittivo invece dei campi di soluzione, e l'interfaccia deve mostrare il messaggio amichevole specificato in RF-7 e Criterio 5.5.

---

## 7. Summary del Modello

| Entità | PK | FK | Campi Chiave | Vincoli Principali |
|--------|----|----|--------------|-------------------|
| **Filamento** | id | - | nome, peso_originale, peso_residuo, materiale | peso_residuo <= peso_originale; materiale in enum |
| **Stampa3D** | id | - | nome, esito, problema_comune | esito in enum di 9 valori |
| **StampaFilamento** | id | id_stampa, id_filamento | peso_consumato | peso_consumato > 0; somma per stampa <= peso totale bobine; validazione RB-2 |

Il modello soddisfa tutti i requisiti specificati:
- RF-1, RF-2: gestione completa dell'entità Filamento
- RF-3, RF-4: gestione completa dell'entità Stampa3D con associazioni
- RF-5, RF-6, RF-7: supporto per endpoint diagnosis e LLM integration
- RF-8, RF-9: operazioni di modifica ed eliminazione con convalida
- RF-10: filtraggio e ricerca abilitati dai campi presenti nelle entità
- RF-11: report e statistiche abilitati dai campi di aggregazione
- RF-12, RF-13: allarmi e indicatori basati su `peso_residuo` e `soglia_allarme`
- RF-14: campo `problema_comune` nell'entità Stampa3D con enum di 9 valori
- RF-15: endpoint `/inizializza` con parsing da file JSON
- RF-16: endpoint `/health` con verifica chiave API
- RB-1 a RB-6: tutte le regole di business sono supportate dalla struttura del modello e dai calcoli derivati
