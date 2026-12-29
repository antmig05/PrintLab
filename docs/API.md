# API REST: Endpoints del Servizio

Questo documento descrive tutti gli endpoint REST dell'applicazione PrintLab, i loro formati di richiesta/risposta, i codici di errore e gli esempi di invocazione con curl. I formati JSON sono allineati alle serializzazioni reali dei controller Spring Boot (Jackson) e del client JavaFX (Gson).

---

## 1. Endpoint di Salute del Servizio

### GET /health
Restituisce lo stato del servizio, il conteggio dei record e verifica la configurazione della chiave API NVIDIA.

**Request:**
- Nessun parametro richiesto (GET puro)

**Response (successo):**
```json
{
  "stato": "ok",
  "record": {
    "bobine": 13,
    "stampe": 12,
    "associazioni": 25
  },
  "llmConfigurato": true
}
```

**Response (LLM non configurato):**
```json
{
  "stato": "ok",
  "record": {
    "bobine": 13,
    "stampe": 12,
    "associazioni": 25
  },
  "llmConfigurato": false
}
```

**Codici di errore:**
- `200 OK` - Restituito sempre, anche se la chiave API è mancante (`llmConfigurato` sarà `false`)

**Esempio curl:**
```bash
curl -i http://localhost:8080/health
```

---

## 2. Inizializzazione Database

### POST /inizializza
Popola o re-popola il database con dati di partenza dal file `data/initial-data.json`. Invocato dal pulsante "Inizializza DB" in S1.

**Request:**
- Nessun corpo richiesto

**Response (successo):**
```json
{
  "record": {
    "bobine": 13,
    "stampe": 12,
    "associazioni": 25
  }
}
```

**Codici di errore:**
- `200 OK` - Inizializzazione completata
- *Nessun altro codice: l'endpoint restituisce sempre 200*

**Nota sulle modalità di inizializzazione:**
- **Inizializzazione all'avvio (AUTOMATICA)**: All'avvio di Spring Boot (`DatabaseInitializer`), il sistema verifica lo stato del database:
  - Se il database **NON ESISTE**: lo crea (schema + tabelle) e lo popola con i dati di esempio da `data/initial-data.json`.
  - Se il database **ESISTE ED È VUOTO** (nessun record in `Filamento`): lo popola con i dati di esempio da `data/initial-data.json`.
  - Se il database **ESISTE E HA DATI**: l'operazione viene **lasciata invariata** per proteggere le personalizzazioni dell'utente.
- **Bottone manuale "Inizializza DB" (MANUALE)**: Cancella **tutti** i dati presenti nel database (tutte le tabelle: `StampaFilamento`, `Stampa3D`, `Filamento`) e li ricarica dai dati di esempio. Se il database non esiste viene creato. Questa operazione sovrascrive qualsiasi dato esistente e restituisce sempre 200 OK.

**Esempio curl:**
```bash
curl -i -X POST http://localhost:8080/inizializza
```

---

## 3. Diagnosi LLM

### POST /api/diagnosis
Accetta l'ID di una stampa e il problema comune selezionato, chiama l'LLM NVIDIA tramite il ciclo Reflection (Generatore → Validatore → revisione) e restituisce un JSON strutturato.

**Request:**
```json
{
  "id_stampa": 3,
  "problema_comune": "Warping"
}
```

**Codici di errore:**
- `200 OK` - Diagnosi riuscita (diagnosi strutturata o fallback strutturato amichevole, RF-7)
- `500 Internal Server Error` - Chiave API NVIDIA non configurata o errore nella chiamata API

**Response (successo - diagnosi strutturata):**
```json
{
  "problema": "Warping",
  "gravita": "Alta",
  "cause_possibili": ["Piattaforma non livellata", "Temperatura eccessiva", "Adesione insufficiente"],
  "soluzione": "Livellare la piattaforma, utilizzare un adesivo (spray stick, kapton), ridurre la temperatura della prima ripresa",
  "azioni_consigliate": ["Livellare il letto prima di ogni stampa, aumentare l'adesione con una brim", "Ridurre la temperatura di stampa del 5-10°C"],
  "parametri_raccomandati": {
    "temperatura_ugello": "200-210°C",
    "temperatura_piatto": "50-60°C",
    "velocita_stampa": "50 mm/s",
    "raffreddamento": "30%",
    "adesione_piatto": "brim"
  }
}
```

**Response (fallback strutturato, RF-7 - diagnostica non disponibile dopo esaurimento iterazioni):**
Stesso schema della risposta di successo, con `problema` = "Diagnosi non disponibile", `gravita` = "Sconosciuta", cause generiche e parametri valorizzati a "non disponibile".

**Response (errore - chiave API non configurata):**
```json
{
  "errore": "Servizio di diagnosi non configurato. Impostare la chiave API NVIDIA nel file di configurazione."
}
```

**Esempio curl:**
```bash
curl -i -X POST http://localhost:8080/api/diagnosis \
     -H "Content-Type: application/json" \
     -d '{"id_stampa": 3, "problema_comune": "Warping"}'
```

---

## 4. Gestione Filamenti (Entità Filamento)

### GET /filamenti
Restituisce l'elenco di tutte le bobine di filamento registrate.

**Request:**
- Nessun parametro richiesto

**Response:**
```json
[
  {
    "id": 1,
    "nome": "PLA Naturale 1kg",
    "marca": "Hatchbox",
    "colore": "Naturale",
    "materiale": "PLA",
    "pesoOriginale": 1000,
    "pesoResiduo": 450,
    "pesoConsumatoTotale": 550,
    "percentualeUtilizzo": 55.0,
    "sogliaAllarme": 100,
    "dataCreazione": "2026-12-17T10:30:00"
  }
]
```

**Codici di errore:**
- `200 OK` - Elenco restituito correttamente

**Esempio curl:**
```bash
curl -i http://localhost:8080/filamenti
```

---

### POST /filamenti
Registra una nuova bobina di filamento.

**Request:**
```json
{
  "nome": "PLA Rosso 2kg",
  "marca": "Sunlu",
  "colore": "Rosso",
  "materiale": "PLA",
  "pesoOriginale": 2000,
  "sogliaAllarme": 100
}
```

**Response (successo):**
```json
{
  "id": 3,
  "nome": "PLA Rosso 2kg",
  "marca": "Sunlu",
  "colore": "Rosso",
  "materiale": "PLA",
  "pesoOriginale": 2000,
  "pesoResiduo": 2000,
  "pesoConsumatoTotale": 0,
  "percentualeUtilizzo": 0.0,
  "sogliaAllarme": 100,
  "dataCreazione": "2026-12-17T10:30:00",
  "ultimaModifica": "2026-12-17T10:30:00"
}
```

**Codici di errore:**
- `400 Bad Request` - Nome già esistente, materiale non valido, peso non positivo
- `422 Unprocessable Entity` - Validazione business rule fallita

**Esempio curl:**
```bash
curl -i -X POST http://localhost:8080/filamenti \
     -H "Content-Type: application/json" \
     -d '{"nome": "PLA Rosso 2kg", "marca": "Sunlu", "colore": "Rosso", "materiale": "PLA", "pesoOriginale": 2000, "sogliaAllarme": 100}'
```

---

### GET /filamenti/{id}
Restituisce i dettagli di una specifica bobina di filamento.

**Request:**
- `id` - ID della bobina (path parameter)

**Response:**
```json
{
  "id": 1,
  "nome": "PLA Naturale 1kg",
  "marca": "Hatchbox",
  "colore": "Naturale",
  "materiale": "PLA",
  "pesoOriginale": 1000,
  "pesoResiduo": 450,
  "pesoConsumatoTotale": 550,
  "percentualeUtilizzo": 55.0,
  "sogliaAllarme": 100,
  "dataCreazione": "2026-12-17T10:30:00",
  "ultimaModifica": "2026-12-17T14:20:00"
}
```

**Codici di errore:**
- `404 Not Found` - ID filamento non esistente

**Esempio curl:**
```bash
curl -i http://localhost:8080/filamenti/1
```

---

### PUT /filamenti/{id}
Modifica una bobina di filamento esistente.

**Request:**
```json
{
  "nome": "PLA Naturale 1kg Aggiornato",
  "marca": "Hatchbox",
  "colore": "Naturale",
  "materiale": "PLA",
  "pesoOriginale": 1000,
  "sogliaAllarme": 50
}
```

**Response (successo):**
```json
{
  "id": 1,
  "nome": "PLA Naturale 1kg Aggiornato",
  "marca": "Hatchbox",
  "colore": "Naturale",
  "materiale": "PLA",
  "pesoOriginale": 1000,
  "pesoResiduo": 450,
  "pesoConsumatoTotale": 550,
  "percentualeUtilizzo": 55.0,
  "sogliaAllarme": 50,
  "dataCreazione": "2026-12-17T10:30:00",
  "ultimaModifica": "2026-12-17T14:35:00"
}
```

**Codici di errore:**
- `400 Bad Request` - Peso originale non positivo, materiale non valido, nome già esistente
- `404 Not Found` - ID filamento non esistente
- `422 Unprocessable Entity` - Validazione business rule fallita

**Esempio curl:**
```bash
curl -i -X PUT http://localhost:8080/filamenti/1 \
     -H "Content-Type: application/json" \
     -d '{"nome": "PLA Naturale 1kg Aggiornato", "marca": "Hatchbox", "colore": "Naturale", "materiale": "PLA", "pesoOriginale": 1000, "sogliaAllarme": 50}'
```

---

### DELETE /filamenti/{id}
Elimina una bobina di filamento esistente.

**Request:**
- `id` - ID della bobina (path parameter)

**Codici di errore:**
- `200 OK` - Eliminazione riuscita (formato: `{ "messaggio": "Bobina eliminata" }`)
- `400 Bad Request` - Non è possibile eliminare: esistono stampe associate negli ultimi 30 giorni (messaggio di errore nel body)
- `404 Not Found` - ID filamento non esistente

**Esempio curl:**
```bash
curl -i -X DELETE http://localhost:8080/filamenti/1
```

---

## 5. Gestione Stampe 3D (Entità Stampa3D)

### GET /stampe
Restituisce l'elenco di tutte le stampe 3D registrate, con supporto a filtri opzionali.

**Request:**
Parametri query opzionali:
- `nome` - Filtra per nome parziale della stampa
- `esito` - Filtra per esito (es. Successo, Fallimento, Ritiro, Warping, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle)
- `materiale` - Filtra per materiale delle bobine usate (PLA, ABS, PETG, TPU, PVA, Altro)
- `data_inizio` - Data inizio intervallo (formato ISO 8601, es. 2026-12-01)
- `data_fine` - Data fine intervallo (formato ISO 8601)

**Response:**
```json
[
  {
    "id": 1,
    "nome": "Test Bench v1",
    "esito": "Successo",
    "descrizione": "Stampa di prova per verifica dimensionale",
    "dataCreazione": "2026-12-17T10:30:00",
    "problemaComune": null,
    "llmDiagnosisJson": null,
    "consumoTotaleFilamento": 250
  }
]
```

**Codici di errore:**
- `200 OK` - Elenco restituito correttamente (anche se vuoto)

**Esempio curl:**
```bash
# Tutte le stampe
curl -i http://localhost:8080/stampe

# Con filtri
curl -i "http://localhost:8080/stampe?esito=Warping&materiale=PLA&data_inizio=2026-12-01"
```

---

### POST /stampe
Registra una nuova stampa 3D associando una o più bobine di filamento.

**Request:**
```json
{
  "nome": "Miniatura Test",
  "esito": "Successo",
  "descrizione": "Stampa di prova per verifica dettaglio",
  "filamenti": [
    {"id_filamento": 1, "peso_consumato": 50},
    {"id_filamento": 2, "peso_consumato": 20}
  ]
}
```

**Response (successo):**
```json
{
  "id": 2,
  "nome": "Miniatura Test",
  "esito": "Successo",
  "descrizione": "Stampa di prova per verifica dettaglio",
  "dataCreazione": "2026-12-17T10:30:00",
  "problemaComune": null,
  "llmDiagnosisJson": null,
  "consumoTotaleFilamento": 70
}
```

**Codici di errore:**
- `400 Bad Request` - Nome stampa vuoto, esito non valido, filamento non esistente
- `409 Conflict` - Somma pesi consumati eccede il peso totale delle bobine associate (violazione RB-3)
- `422 Unprocessable Entity` - Peso consumato eccede il residuo disponibile nella bobina (violazione RB-2)

**Esempio curl:**
```bash
curl -i -X POST http://localhost:8080/stampe \
     -H "Content-Type: application/json" \
     -d '{"nome": "Miniatura Test", "esito": "Successo", "descrizione": "Stampa di prova", "filamenti": [{"id_filamento": 1, "peso_consumato": 50}, {"id_filamento": 2, "peso_consumato": 20}]}'
```

---

### GET /stampe/{id}
Restituisce i dettagli di una specifica stampa 3D.

**Request:**
- `id` - ID della stampa (path parameter)

**Response:**
```json
{
  "id": 1,
  "nome": "Test Bench v1",
  "esito": "Successo",
  "descrizione": "Stampa di prova per verifica dimensionale",
  "dataCreazione": "2026-12-17T10:30:00",
  "problemaComune": null,
  "llmDiagnosisJson": null,
  "consumoTotaleFilamento": 250
}
```

**Codici di errore:**
- `404 Not Found` - ID stampa non esistente

**Esempio curl:**
```bash
curl -i http://localhost:8080/stampe/1
```

---

### GET /stampe/{id}/filamenti
Restituisce l'elenco delle bobine di filamento utilizzate da una specifica stampa 3D.

**Request:**
- `id` - ID della stampa (path parameter)

**Response (successo):**
```json
[
  {
    "idFilamento": 5,
    "nomeFilamento": "PETG Trasparente",
    "materiale": "PETG",
    "pesoConsumato": 150
  },
  {
    "idFilamento": 6,
    "nomeFilamento": "PETG Verde",
    "materiale": "PETG",
    "pesoConsumato": 150
  }
]
```

**Codici di errore:**
- `200 OK` - Elenco restituito correttamente (anche se vuoto)
- `404 Not Found` - ID stampa non esistente

**Esempio curl:**
```bash
curl -i http://localhost:8080/stampe/3/filamenti
```

---

### GET /stampe/filamenti
Restituisce una mappa che associa a ogni ID stampa l'elenco delle bobine utilizzate.
Usato da S2 per caricare lo storico in una singola richiesta.

**Request:**
- Nessun parametro richiesto

**Response (successo):**
```json
{
  "1": [
    {
      "idFilamento": 1,
      "nomeFilamento": "PLA Bianco",
      "materiale": "PLA",
      "pesoConsumato": 40
    },
    {
      "idFilamento": 2,
      "nomeFilamento": "PLA Nero",
      "materiale": "PLA",
      "pesoConsumato": 40
    }
  ],
  "3": [
    {
      "idFilamento": 5,
      "nomeFilamento": "PETG Trasparente",
      "materiale": "PETG",
      "pesoConsumato": 150
    }
  ]
}
```

**Codici di errore:**
- `200 OK` - Mappa restituita correttamente (anche se vuota)

**Esempio curl:**
```bash
curl -i http://localhost:8080/stampe/filamenti
```

---

## 6. Regole di Business negli Endpoint

### Punto 5: Tracciamento Consumo Cumulativo per Tipo di Materiale (RB-5)

Questa regola è implementata nell'endpoint **GET /consumo-materiale**, che raggruppa il consumo totale per tipo di materiale.

**GET /consumo-materiale**
Restituisce il consumo cumulativo di filamento raggruppato per materiale.

**Request:**
- Nessun parametro richiesto

**Response:**
```json
[
  {
    "materiale": "PLA",
    "consumoTotale": 1550,
    "pesoTotaleOriginale": 5000,
    "residuoTotale": 3450
  },
  {
    "materiale": "ABS",
    "consumoTotale": 800,
    "pesoTotaleOriginale": 2000,
    "residuoTotale": 1200
  }
]
```

**Descrizione:** L'endpoint esegue una query SQL nativa equivalente a:
```sql
SELECT f.materiale,
       COALESCE(SUM(sf_agg.consumato), 0),
       SUM(f.peso_originale),
       SUM(f.peso_originale) - COALESCE(SUM(sf_agg.consumato), 0)
FROM filamenti f
LEFT JOIN (
    SELECT id_filamento, SUM(peso_consumato) AS consumato
    FROM stampe_filamento
    GROUP BY id_filamento
) sf_agg ON sf_agg.id_filamento = f.id
GROUP BY f.materiale
ORDER BY f.materiale;
```
I campi restituiti sono `materiale`, `consumoTotale`, `pesoTotaleOriginale`, `residuoTotale` (DTO `ConsumoMaterialeDto`).

**Codici di errore:**
- `200 OK` - Risultati del raggruppamento per materiale

**Esempio curl:**
```bash
curl -i http://localhost:8080/consumo-materiale
```

---

### Punto 6: Calcolo Percentuale Utilizzo per Bobina (RB-6)

Questa regola è implementata nell'endpoint **GET /filamenti/{id}/percentuale** che calcola e restituisce la percentuale di utilizzo e il peso consumato per una specifica bobina, con il campo `calcolo_coerente` per verificare la coerenza dei dati.

**GET /filamenti/{id}/percentuale**
Restituisce i calcoli di percentuale di utilizzo per una specifica bobina.

**Request:**
- `id` - ID della bobina (path parameter)

**Response:**
```json
{
  "id": 1,
  "nome": "PLA Naturale 1kg",
  "peso_originale": 1000,
  "peso_residuo": 450,
  "peso_consumato": 550,
  "percentuale_utilizzo": 55.0,
  "calcolo_coerente": true
}
```

**Descrizione:** I campi sono calcolati secondo le formule:
- `peso_consumato = peso_originale - peso_residuo`
- `percentuale_utilizzo = (peso_consumato / peso_originale) * 100`

Il campo `calcolo_coerente` indica se i valori memorizzati (`pesoConsumatoTotale`, `percentualeUtilizzo`) sono coerenti con il calcolo derivato (`true` se coerenti, `false` se necessitano di aggiornamento).

**Codici di errore:**
- `404 Not Found` - ID filamento non esistente

**Esempio curl:**
```bash
curl -i http://localhost:8080/filamenti/1/percentuale
```

---

## 7. Riepilogo Codici di Errore

| Codice | Significato | Descrizione |
|--------|-------------|-------------|
| `200 OK` | Successo | L'operazione è stata completata con successo |
| `400 Bad Request` | Errore di richiesta | Parametri mancanti, formato JSON non valido, valori non validi |
| `404 Not Found` | Non trovato | ID risorsa specificata non esistente nel database |
| `409 Conflict` | Conflitto | Violazione di regole di business (es. somma pesi > peso totale bobine, RB-3) |
| `422 Unprocessable Entity` | Entità non processabile | Violazione di regole business RB-2 (peso > residuo disponibile) |
| `500 Internal Server Error` | Errore interno | Errore imprevisto nel server (es. LLM NVIDIA non configurato) |

---

## 8. Esempi Completi di Utilizzo

### Esempio 1: Flusso completo di registrazione stampa

```bash
# 1. Verifica stato servizio
curl -i http://localhost:8080/health

# 2. Visualizza bobine disponibili
curl -i http://localhost:8080/filamenti

# 3. Registra nuova stampa con più materiali
curl -i -X POST http://localhost:8080/stampe \
     -H "Content-Type: application/json" \
     -d '{"nome": "Modello Prototype", "esito": "Successo", "filamenti": [{"id_filamento": 1, "peso_consumato": 100}, {"id_filamento": 2, "peso_consumato": 50}]}'

# 4. Verifica consumo per materiale
curl -i http://localhost:8080/consumo-materiale

# 5. Verifica percentuale utilizzo bobina
curl -i http://localhost:8080/filamenti/1/percentuale

# 6. Invoca diagnosi LLM
curl -i -X POST http://localhost:8080/api/diagnosis \
     -H "Content-Type: application/json" \
     -d '{"id_stampa": 1, "problema_comune": "Warping"}'
```

### Esempio 2: Inizializzazione database

```bash
# Inizializzazione automatica all'avvio (se DB vuoto)
# Viene eseguita automaticamente dal servizio (DatabaseInitializer)

# Inizializzazione manuale tramite bottone "Inizializza DB" (reset completo)
curl -i -X POST http://localhost:8080/inizializza
```

### Esempio 3: Gestione errori

```bash
# Tentativo di consumare più filamento di quanto disponibile
curl -i -X POST http://localhost:8080/stampe \
     -H "Content-Type: application/json" \
     -d '{"nome": "Fallita", "esito": "Fallimento", "filamenti": [{"id_filamento": 1, "peso_consumato": 999}]}'

# Risposta attesa: 422 Unprocessable Entity
# Body: {"errore": "Peso consumato eccede il residuo disponibile nella bobina", "codice_regola": "RB-2"}
```
