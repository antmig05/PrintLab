# SPECification: 3D Printing Filament & Print Management Application

## 1. Obiettivo
L'obiettivo di questo progetto è costruire un'applicazione **JavaFX** con un backend **Spring Boot** che funzioni da gestionale per il tracciamento di **bobine di filamento** e **stampe 3D**. L'app deve permettere all'utente (singolo) di:
- Registrare e organizzare le bobine di filamento (marca, colore, materiale, peso, nome).
- Inserire le proprie stampe 3D, selezionando i materiali usati e il peso per ciascun materiale, e registrare l'esito.
- Selezionare una stampa e visualizzare i problemi comuni associati tramite menu a tendina, l'utente può invocare un llm per ottenere una diagnosi sui problemi di stampa.
- L'applicazione è progettata per un **database MySQL locale** e un **unico utente**, senza funzionalità di autenticazione o ruoli multipli.

---

## 2. Requisiti Funzionali (RF1 ... RF16)

| ID | Requisito |
|----|-----------|
| **RF‑1** | L'utente può registrare una nuova bobina di filamento fornendo **nome**, **marca**, **colore**, **materiale** e **peso** (in grammi). |
| **RF‑2** | L'utente può visualizzare l'elenco delle bobine di filamento già registrate. |
| **RF‑3** | L'utente può registrare una nuova stampa 3D fornendo **nome**, selezionando una o più **bobine** usate, il **peso** di ciascuna bobina consumata e una breve descrizione dell'esito (successo, fallimento, difetti). |
| **RF‑4** | L'utente può visualizzare l'elenco delle stampe 3D già registrate. |
| **RF‑5** | L'utente può selezionare una stampa dall'elenco e invocare l'**LLM** per ottenere una diagnosi strutturata in JSON sui problemi riscontrati. |
| **RF‑6** | L'API di diagnosi espone l'endpoint `POST /api/diagnosis` che accetta l'ID della stampa e restituisce un oggetto JSON rielaborato con i consigli strutturati. |
| **RF‑7** | L'applicazione gestisce l'errore e visualizza messaggi di feedback in caso di input non validi o fallback dell'API. |
| **RF‑8** | L'utente può **modificare** una bobina di filamento esistente (aggiornare nome, marca, colore, materiale, peso). |
| **RF‑9** | L'utente può **eliminare** una bobina di filamento esistente, con convalida che non siano associate stampe recenti, l'eliminazione viene fatta tramite un menù a scomparsa (tasto destro sulla riga). |
| **RF‑10** | L'utente può **ricercare e filtrare** le stampe per nome, esito, materiale usato o intervallo date. |
| **RF‑11** | L'applicazione genera **statistiche e report** sul consumo totale di filamento, per materiale, per stampa, e nel tempo. |
| **RF‑12** | L'utente riceve **notifiche** quando il residuo di una bobina scende sotto una soglia configurabile (es. di default 100g). |
| **RF‑13** | L'applicazione mostra una **panoramica visiva** del livello residuo di tutte le bobine con indicatori colorati (verde, giallo, rosso) per stato di disponibilità. |
| **RF‑14** | L'interfaccia Diagnosi AI espone un **menu a tendina "Problema comune"** con un elenco prestabilito di problemi frequenti di stampa 3D (Warping, Stringing, Ritiro, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle), permettendo all'utente di selezionare rapidamente un problema. |
| **RF‑15** | L'applicazione espone un endpoint `POST /inizializza` che, tramite un pulsante nell'interfaccia, cancella tutti i dati presenti nel database e li ricarica con dati di partenza letti da un file JSON contenente l'elenco iniziale di bobine e stampe di esempio. |
| **RF‑16** | L'applicazione espone un endpoint `GET /health` che verifica lo stato del servizio, restituendo { "stato": "ok", "record": { ... },"llmConfigurato": true/false } e verificando che la chiave api è definita e non vuota (risponde 200 anche se la chiave non c'è). |

---

## 3. Modalità di Business (Business Scenarios)

### 3.1. Registrazione di una bobina di filamento
- **Attore**: Utente finale (singolo).
- **Precondizione**: L'applicazione è avviata e connessa al database MySQL locale.
- **Events**:
  1. L'utente compila il modulo "Nuova bobina" con nome, marca, materiale, colore, peso.
  2. L'utente conferma la registrazione.
  3. Il sistema persiste la bobina nel database e la mostra nell'elenco filamenti.

### 3.2. Registrazione di una stampa 3D
- **Attore**: Utente finale (singolo).
- **Precondizione**: L'utente ha almeno una bobina registrata.
- **Events**:
  1. L'utente dà un nome alla stampa.
  2. L'utente seleziona una o più bobine usate dalla propria collezione.
  3. Per ogni bobina selezionata, l'utente inserisce il peso consumato (in grammi).
  4. L'utente seleziona l'esito (es. "Successo", "Fallimento", "Ritiro", "Warping", "Ostruzione").
  5. Il sistema salva la stampa associata alle bobine e ai pesi.

### 3.3. Diagnosi di una stampa tramite LLM 
- **Attore**: Utente finale (singolo).
- **Precondizione**: Esiste almeno una stampa registrata e l'utente è sulla schermata S1 – Panoramica Generale.
- **Events**:
  1. Sulla schermata S1, nell'area laterale destra dedicata **Diagnosi AI**, l'utente seleziona una stampa dalla lista centrale.
  2. L'utente può scegliere un problema dall'elenco dei **problemi comuni di stampa 3D** (es. "Warping", "Stringing", "Ritiro", "Ostruzione", "Delaminazione", "Ponteggio fallito", "Arricciamento (Curling)", "Piccole bolle") avvalendosi anche del menu a tendina RF‑14.
  3. L'utente clicca sul pulsante "Genera diagnosi" nella colonna Diagnosi AI.
  4. L'applicazione invia una richiesta `POST /api/diagnosis` con l'ID della stampa e il problema selezionato dal menu a tendina.
  5. Il backend richiama l'API NVIDIA LLM (es. `https://integrate.api.nvidia.com/v1`) con il prompt descrittivo.
  6. Il LLM restituisce un JSON strutturato.
  7. La diagnosi JSON appare nella stessa colonna Diagnosi AI, eliminando eventuali diagnosi precedenti.

### 3.4. Inizializzazione database 
- **Attore**: Utente finale (singolo), in fase di prima installazione o reset dati.
- **Precondizione**: L'applicazione è avviata, il database MySQL è collegato (può non esistere, essere vuoto, o contenere dati).
- **Events**:
  1. **Inizializzazione AUTOMATICA all'avvio del servizio**: All'avvio di Spring Boot, il sistema verifica lo stato del database:
     - Se il database **NON ESISTE**: lo crea (schema + tabelle) e lo popola con i dati di `data/initial-data.json`
     - Se il database **ESISTE ED È VUOTO** (nessun record in `Filamento`): lo popola con i dati di `data/initial-data.json`
     - Se il database **ESISTE E HA DATI**: **NON FA NULLA** - lascia invariato il database (protegge personalizzazioni utente)
  2. L'utente fa clic sul pulsante "Inizializza DB" presente nella schermata S1 – Panoramica Generale (o nella schermata di benvenuto).
  3. L'applicazione invia una richiesta `POST /inizializza`.
  4. **Inizializzazione MANUALE (bottone)**: Se il database non esiste viene creato, altrimenti vengono cancellati tutti i dati e sovrascritti con i dati di `data/initial-data.json`
  5. Il backend legge il file JSON locale (classpath: `data/initial-data.json`) contenente l'elenco di bobine di esempio e di stampe di esempio.
  6. I dati vengono inseriti nel database: inizialmente un numero definito di bobine (con marca, colore, materiale, peso, nome) e un numero di stampe di esempio (collegate a quelle bobine con pesi e esiti vari).
  7. Al termine, l'utente vede i dati inseriti nell'elenco bobine e stampe, pronto per essere utilizzato sin dall'avvio senza dover inserire manualmente i dati di base.
  8. Inoltre `POST /inizializza` restituisce il conteggio dei record nel formato { "record": { "bobine": X, "stampe": Y } }.

---

## 4. Schermate dell'Applicazione

### S1 – Panoramica Generale (Overview)
Descrizione: Schermata principale con accesso rapido a filamenti, stampe e diagnosi. L'interazione con l'LLM NVIDIA avviene esclusivamente qui, in una colonna laterale dedicata.
Layout:
- **Pannello sinistro**: non più aree verticali sovrapposte, ma:
  1. **In alto**: Titolo e sintesi del progetto.
  2. **Al centro**: Elenco bobine sintetico con nome, marca, peso residuo.
  3. **In basso a sinistra**: Controlli e impostazioni varie.
- **Centro**: storico delle stampe 3D, visualizzato in forma di lista o card con nome, materiale usato, esito e peso totale.
- **Destra**: **Colonna laterale Diagnosi AI** (altezza fissa o scrollabile), composta da:
  - Un **menu a tendina "Problema comune"** (corrispondente a RF‑14) con l'elenco dei problemi frequenti di stampa 3D (Warping, Stringing, Ritiro, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle).
  - Un pulsante "Genera diagnosi" per invocare l'LLM.
  - Un'area di output dove viene visualizzato il JSON di diagnosi ricevuto.
  - Eventuali messaggi di stato (connessione in corso, errore API, diagnosi pronta).
- **Sinistra in basso**: **Pulsante "Inizializza DB"** (nuovo) che invia la richiesta POST /inizializza per popolare il database con dati di esempio da file JSON.
Componenti principali:
- ListView/TreeView per le bobine in alto/centro a sinistra.
- Tabella o card per le stampe nel centro.
- **Diagnosi AI** colonna laterale destra con menu problema (RF‑14) pulsante e output JSON.
- Pulsante "Nuova Stampa" che apre la schermata S2.
- **Pulsante "Inizializza DB"** che popola il database con dati di esempio.

### S2 – Aggiungi Stampa / Visualizza Stampe
Descrizione: Schermata duale per creare una nuova stampa e visualizzare l'elenco di tutte le stampe esistenti.
Layout:
- **Area superiore/sinistra**: form per registrare una nuova stampa.
  - Campo "Nome stampa" (testo).
  - Selector a discesa per scegliere una o più bobine disponibili.
  - Campo "Peso consumato" per ogni bobina selezionata (input numerico).
  - ComboBox "Esito" (Successo, Fallimento, Ritiro, Warping, Ostruzione).
  - Pulsante "Salva Stampa".
- **Area centrale/destra**: elenco di tutte le stampe già registrate.
  - Tabella con colonne: Nome, Bobine usate (riepilogo), Peso totale, Esito, Peso residuo bobine.
  - Pulsante "Visualizza Dettagli" per ciascuna riga.
Componenti principali:
- Form con validazione RB1/RB2 (peso residuo bobina).
- Tabella aggiornata in tempo reale al salvataggio.
- Collegamento diretto alla schermata S3 (dettaglio bobina) da una stampa.
- **Nota**: Il pulsante "Diagnosi LLM" NON è presente qui, poiché l'interazione AI è riservata alla schermata S1.

### S3 – Dettaglio Bobine con Filtri
Descrizione: Schermata dedicata alla visualizzazione e gestione dettagliata delle bobine di filamento.
Layout:
- **Barra dei filtri** (in alto): campi per filtrare l'elenco delle bobine.
  - Campo "Nome" (testo/parziale).
  - Campo "Marca" (testo/autocomplete).
  - Campo "Materiale/Tipo" (testo o scelta da palette colori).
- **Area centrale**: elenco delle bobine che soddisfano i filtri applicati.
  - Tabella con colonne: Nome, Marca, Colore, Materiale, Peso originale, Peso residuo, Peso consumato (ultima stampa), Azioni (modifica, eliminazione).
- **Area inferiore/opzionale**: statistiche rapide sul filamento residuo totale.
Componenti principali:
- Campo di ricerca live mentre l'utente digita.
- Possibilità di ordinare per qualsiasi colonna.
- Menù a scomparsa sulla tabella (`ContextMenu`), per l'eliminazione delle bobine
- Collegamento diretto alla registrazione di una nuova stampa (S2) partendo da una bobina selezionata.
- Nessuna funzionalità di diagnosi LLM (riservata a S1).

---

## 5. Criteri di Accettazione (Formato DATO, QUANDO e ALLORA)

### 5.1. Registrazione di una bobina valida
> **DATO** l'utente è sulla schermata **S3 – Dettaglio Bobine con Filtri**
> **QUANDO** l'utente compila tutti i campi con valori validi (nome non vuoto, marca esistente, colore descrizione, peso numerico positivo)
> **E** l'utente clicca sul pulsante "Salva"
> **ALLORA** la bobina viene persistita nel database e compare nell'elenco "Filamento List" con i dati inseriti.

### 5.2. Registrazione di una stampa con più materiali
> **DATO** l'utente è sulla schermata **S2 – Aggiungi Stampa / Visualizza Stampe**
> **QUANDO** l'utente inserisce un nome, seleziona una o più bobine dall'elenco disponibile e inserisce un peso positivo per ciascuna
> **E** l'utente seleziona un esito dalla combo box e clicca "Salva"
> **ALLORA** la stampa viene salvata con l'associazione alle bobine e ai relativi pesi, e compare nell'elenco "Print List".

### 5.3. Diagnosi LLM riuscita (solo da S1, con selezione problema RF‑14)
> **DATO** l'utente è sulla schermata **S1 – Panoramica Generale** e nella **colonna Diagnosi AI** laterale destra
> **QUANDO** l'utente seleziona una stampa dalla lista centrale, sceglie un problema dall'elenco menu a tendina "Problema comune" (es. Warping, Stringing, Ritiro, Ostruzione, Delaminazione, Ponteggio fallito, Arricciamento (Curling), Piccole bolle) e clicca "Genera diagnosi"
> **E** l'API `POST /api/diagnosis` viene chiamata con l'ID della stampa e il problema selezionato 
> **E** il backend invia un prompt all'LLM NVIDIA descrivendo il problema della stampa (incluse bobine usate e esito)
> **ALLORA** il sistema riceve un oggetto JSON con campi strutturati (es. `{ "problema": "...", "gravita" : "...", "cause_possible": [...], "soluzione": "...", "azioni_consigliate": [...], "parametri_raccomandati": {...} }`)
> **AND** il JSON viene visualizzato nella **colonna Diagnosi AI** della schermata S1 in modo leggibile, sostituendo eventuali diagnosi precedenti.

### 5.4. Gestione degli errori di input
> **DATO** l'utente tenta di salvare una bobina compilando un campo peso con un valore negativo o non numerico
> **QUANDO** l'utente clicca "Salva"
> **ALLORA** il sistema mostra un messaggio di errore inline (es. "Peso deve essere un numero positivo") e non salva la bobina.

### 5.5. Fallback API non disponibile
> **DATO** l'utente invoca la diagnosi LLM dalla schermata S1
> **QUANDO** l'API esterna NVIDIA non risponde o restituisce un errore (es. 500, timeout)
> **ALLORA** l'applicazione visualizza nella **colonna Diagnosi AI** un messaggio di errore amichevole ("Impossibile contattare il servizio di diagnosi, riprova più tardi") e non crasha l'interfaccia. L'input utente nella colonna rimane salvato per un tentativo successivo.

### 5.6. Modifica bobina esistente
> **DATO** l'utente visualizza l'elenco bobine (dalla schermata **S1** o **S3**) e seleziona una riga da modificare
> **QUANDO** l'utente aggiorna uno o più campi (nome, marca, colore, peso) e conferma le modifiche
> **ALLORA** la bobina nel database viene aggiornata e l'elenco riflette i nuovi valori; se il peso viene ridotto, il residuo viene ricalcolato di conseguenza.

### 5.7. Eliminazione bobina con convalida
> **DATO** l'utente seleziona una bobina dall'elenco (dalla schermata **S3**), apre il menù a scomparsa con il tasto destro e clicca `Elimina Bobina`
> **QUANDO** il sistema verifica che non esistano stampe associate alle ultime 30 giorni
> **ALLORA** se non ci sono stampe recenti, la bobina viene rimossa e tutte le referenze vengono pulite; altrimenti viene mostrato un errore "Impossibile eliminare: esistono stampe associate".

### 5.8. Filtraggio stampe
> **DATO** l'utente è sull'elenco stampe (schermata **S2**) e seleziona i criteri di ricerca (nome, esito, materiale)
> **QUANDO** l'utente conferma i filtri
> **ALLORA** l'elenco viene aggiornato mostrando solo le stampe che soddisfano tutti i criteri selezionati.

### 5.9. Notifica basso livello filamento
> **DATO** il residuo di una bobina scende sotto la soglia configurabile
> **QUANDO** l'applicazione viene avviata o l'utente visualizza l'elenco bobine (dalle schermate **S1** o **S3**)
> **ALLORA** viene mostrato un indicatore visivo (es. colore rosso o icona avviso) accanto alla bobina interessata.

### 5.10. Inizializzazione database riuscita
> **DATO** l'utente fa clic sul pulsante "Inizializza DB" nella schermata S1
> **QUANDO** l'applicazione invia la richiesta `POST /inizializza`
> **E** il backend legge il file JSON locale `data/initial-data.json` contenente dati di partenza per bobine e stampe
> **E** i dati vengono inseriti nel database: un numero definito di bobine (con marca, materiale, colore, peso, nome) e un numero di stampe di esempio (collegate a quelle bobine con pesi ed esiti vari)
> **ALLORA** il database viene popolato e l'utente vede i nuovi record nell'elenco bobine e nell'elenco stampe (schermata S2); compare un messaggio di conferma "Database inizializzato con successo con X bobine e Y stampe di esempio".

### 5.11. Panoramica visiva livello bobine
> **DATO** l'utente visualizza la panoramica bobine (dalle schermate **S1** o **S3**)
> **QUANDO** il sistema calcola lo stato residuo per ciascuna bobina (peso residuo vs peso originale)
> **ALLORA** ogni bobina viene mostrata con indicatore colorato: **verde** (residuo > 30%), **giallo** (residuo 10-30%), **rosso** (residuo < 10%), permettendo all'utente di avere una visione immediata dello stato delle proprie scorte.

---

## 6. Regole di Business (RB1 ... RB6)

### RB‑1: Riduzione peso residuo bobina alla registrazione stampa
> **DESCRIZIONE**: Al momento della registrazione di una stampa 3D, per ciascuna bobina selezionata, il peso residuo rimanente della bobina nel magazzino viene ridotto della quantità di filamento consumato dalla stampa. Questo garantisce che il tracciamento del materiale rimanente sia sempre aggiornato e coerente con le stampe effettuate.
> **DATO** l'utente registra una nuova stampa selezionando una bobina e specificando il peso consumato
> **QUANDO** la stampa viene salvata nel sistema
> **ALLORA** il peso residuo della bobina (peso residuo attuale - peso consumato) viene aggiornato nel registro delle bobine e riflessato immediatamente nell'elenco filamenti.

### RB‑2: Non è possibile consumare più filamento di quanto disponibile
> **DESCRIZIONE**: Il sistema deve impedire la registrazione di una stampa se il peso consumato dalla stampa eccede il peso residuo disponibile nella bobina selezionata.
> **DATO** l'utente tenta di registrare una stampa con un peso consumato superiore al peso residuo della bobina
> **QUANDO** l'utente clicca "Salva"
> **ALLORA** il sistema mostra un errore di convalida ("Peso consumato eccede il residuo disponibile nella bobina") e blocca il salvataggio fino a quando non si corregge l'input.

### RB‑3: Associazione multimodale bobina-stampa
> **DESCRIZIONE**: Una stampa può utilizzare più bobine contemporaneamente, e il peso totale consumato deve essere la somma dei pesi individuali per ciascuna bobina. Il sistema deve verificare che la somma dei pesi consumati non superi il peso totale di tutte le bobine associate.
> **DATO** l'utente registra una stampa con più bobine e pesi individuali
> **QUANDO** l'utente clicca "Salva"
> **ALLORA** il sistema verifica che la somma dei pesi consumati sia minore o uguale al peso totale delle bobine selezionate; in caso contrario, rifiuta la registrazione e mostra un messaggio di errore.

### RB‑4: Allerta basso livello filamento
> **DESCRIZIONE**: Quando il residuo di una bobina scende sotto una soglia configurabile (default 100g), il sistema deve segnalare visivamente all'utente il rischio di esaurimento del materiale.
> **DATO** il peso residuo di una bobina < soglia configurabile
> **QUANDO** l'utente visualizza l'elenco bobine o la panoramica
> **ALLORA** ogni bobina con residuo < soglia viene evidenziata con colore/icone di avviso e viene mostrata una notifica sul pannello.

### RB‑5: Tracciamento consumo cumulativo per tipo di materiale
> **DESCRIZIONE**: Il sistema deve tenere traccia del consumo totale di filamento per ciascun tipo di materiale (es. PLA, ABS, PETG, TPU) tra tutte le stampe, permettendo all'utente di vedere quanto di ciascun materiale è stato utilizzato nel tempo.
> **DATO** l'utente visualizza le statistiche consumo materiale nella schermata 3
> **QUANDO** il sistema calcola il totale dei pesi consumati raggruppati per materiale associato alle bobine
> **ALLORA** viene presentata una panoramica a tabella con il consumo per materiale e il residuo totale per tipo.

### RB‑6: Calcolo consumi e percentuale di utilizzo per bobina
> **DESCRIZIONE**: Per ogni bobina registrata, il sistema calcola il peso consumato cumulato (`peso_originale - peso_residuo`) e la percentuale di utilizzo della bobina rispetto al peso iniziale, così da mostrare in modo immediato quanto filamento è stato effettivamente sfruttato.
> **DATO** l'utente visualizza il dettaglio di una bobina nella schermata S3
> **QUANDO** il sistema legge `peso_originale` e `peso_residuo` della bobina
> **ALLORA** vengono calcolati e visualizzati `peso_consumato = peso_originale - peso_residuo` e `percentuale_utilizzo = (peso_consumato / peso_originale) * 100`.

---
