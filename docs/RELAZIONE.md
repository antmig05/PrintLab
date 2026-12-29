# Relazione di progetto - PrintLab

## 1 Caso d'uso, architettura e scelte progettuali

### 1.1 Caso d'uso
**PrintLab** è un'applicazione per un singolo utente (maker appassionato di stampa 3D) pensata per gestire in modo ordinato il magazzino di **bobine di filamento** e registrare lo **storico di stampa 3d**, andando ad ottenere se c'è stato un difetto sulla stampa una **diagnosi assisstita tramite LLM**.

### 1.2 Architettura
L'architettura del sistema è distribuita del tipo client-server, suddivisa in due progetti Maven indipendenti:

- **`service/` (Spring Boot 3.5 + Spring Data JPA + MySQL)**: espone le API REST su porta 8080, gestisce tute le regole di business e rappresenta l'unico componente autorizzato a interrogare i db mysql e il modello llm.
- **`app/` (JavaFX 21)**: interfaccia grafica disaccoppiata dal backend, comunica esclusivamente tramite chiamate HTTP con risposte e richieste in formato JSON tramite **PrintLabClient**, il quale delega tutte le operazioni all'**EsecutoreAsincrono** il quale esegue le operazioni tramite task senza mai bloccare l'interfaccia.

L'interfaccia è organizzata con una navbar fissa per girare tra le tre schermate:
- **Panoramica**: da una visione panoramica di stampe e filamenti, inoltre ha l'interazione con il modello linguistico per eseguire **diagnosi** su una particolare stampa
- **Stampe**: è dove vengono **registrate nuove stampe** con i filamenti che si sono usati, con validazione dei residui
- **Bobine**: filtraggio delle bobine per la ricerca, si possono **aggiungere/modificare le bobine**, inoltre c'è la possibilità di eliminazione con **menu a scomparsa** solo se la bobina non ha stampe recenti entro i 30gg.

### 1.3 Modello dati
Il modello dei dati è basato su tre entità relazionali
- **Filamento**: è l'entità che raccoglie tutti i dati relativi ad uno specifico filamento (`nome` univoco, `marca`, `colore`, `materiale`, `pesoOriginale`, `pesoResiduo`, `pesoConsumatoTotale`, `percentualeUtilizzo`,`sogliaAllarme`)
- **Stampa3D**: qui ci sono i dati relativi ad una specifica stampa (`nome`, `esito` su 9 valori, `descrizione`, `dataCreazione`, `problemaComune` su 8 valori, `llmDiagnosisJson`, `consumoTotaleFilamento`)
- **StampaFilamento**: entità associativa molti-a-molti, la quale collega i filamenti alla relativa stampa in cui sono stati utilizzati tramite gli id, c'è un vincolo univoco il quale permette a una stampa di consumare più di un filamento e più filamenti possono comparire in più stampe

### 1.4 Design Pattern
- **Chain of Responsibility**: prima di salvare una stampa `PrintValidationChain` esegue in sequenza `Rb2Handler` (residuo sufficiente) → `Rb3Handler` (somma consumi
≤ peso originale totale) → `Rb1Handler` (aggiornamento residui e percentuali) → `Rb4Handler` (rilevamento bobine sotto soglia). Ogni regola è isolata e facilmente estendibile e testabile.
- **Reflection**: pattern di tipo agentico, usato nella diagnosi del modello LLM, la quale non viene mai inoltrata grezza all'utente ma attraversa un ciclo di validazione, se la risposta non è giusta viene rimandata con un fallback (max 3 iterate).
- **Facade**: viene usato sia dal client che dal server, il quale centralizza il coordinamento tra controller REST, srvizi e repository lato server (`PrintLabFacade`), invece lato client (`PrintLabClient`) gestisce le chiamate HTTP per tutte e 3 le schermate dell'applicazione  

### 1.5 Scelte Progettuali
- **Rimozione del design pattern Observer in fase di refactoring**: è stato rimosso il pattern Observer perchè all'inizio avevo pensato fosse utile per aggiornare tutte le schermate insieme quando veniva invocata una chiamata HTTP per modificare o aggiungere qualcosa, ma poi essendo che l'applicazione ha una singola schermata attiva in ogni momento vengono aggiornate in automatico quando vengono ricaricate. All'inizio era usato per aggiornare gli indicatori [RB4] ma esso resta coperto dal suo handler e dal calcolo diretto Filamento.getStatoIndicatore() lato client.
- **Gestione centralizzata errori**: `@RestControllerAdvice` (**GestoreErrori**) per garantire risposte **{"errore": "..."}** anche su JSON malformati o parametri non convertibili.
- **Tema scuro JavaFX**: utilizzo di `atlantafx-base` (`PrimerDark`) integrato da `styles.css` per leggibilità di badge esito, barre residuo e output diagnosi formattato (`DiagnosiFormatter`), e inserito per avere una visione migliore del progetto.

## 2 Provenienza dei dati e modalità di generazione

I dati iniziali dell'applicazione sono contenuti nel file `service/src/main/resources/data/initial-data.json` e non richiedono connessioni al modello.

Il dataset contiene **50 record** tra bobine, stampe e associazioni coerenti tra loro.

I dati sono stati generati dal modello linguistico nemotron, tramite prompt contenuto nel file progettuale `docs/GENERAZIONE_DATI.md`

## 3 Funzionalità basata sul modello linguistico

Dalla schermata **Panoramica** l'utente può selezionare una stampa dallo storico, scegliere un difetto dal menu a tendina (*Warping*, *Stringing*, *Ritiro*, *Ostruzione*, *Delaminazione*, *Ponteggio fallito*, *Arricciamento (Curling)*, *Piccole bolle*) che ha riscontrato durante la stampa e cliccare su **Genera Diagnosi**.

L'app invoca in modo asincrono l'endpoint **POST api/diagnosis**, il backend invoca il modello e si fa generare una risposta da dare all'utente. Per ridurre latenza ed evitare attese infinite sono stati messi dei tempi di timeout sul tempo di risposta del modello e sul tempo di connessione al modello.

Al modello vengono inviati solo i dati necessari tecnici per elaborare una diagnosi evitando dati personali.

### Validazione con il ciclo di Reflection
La validazione è costituita in 3 step
1. **Generazione**: si costruisce il prompt e lo si manda al modello tramite `NvidiaLlmClient`.
2. **Validazione**: viene validato ripulendo eventuali blocchi di markdown, verifica del parsing JSON con la presenza di tutti i dati richiesti, controllando la **coerenza della risposta** rispetto ai dati in input (es. se la stampa selezionata ha come filamento usato PLA allora la correzione da effettuare non sarà sicuramente `temperatura_ugello = 100°`, poichè a quelle temperature la stampante non stampa quel tipo di filamento)
3. **Revisione o Fallback**: se la validazione fallisce gli errori specifici vengono reinviati al modello con un secondo tentativo fino al massimo di 3 iterate, se il modello non arriva a conclusione dopo 3 iterate viene mostrato un messaggio di fallback all'utente. Le diagnosi valide vengono salvate come proprietà della stampa stessa.

### Prompt utilizzato
```text                                                                                                                                                                                                       
Sei un esperto di stampa 3D. Analizza la seguente stampa e fornisci una diagnosi strutturata in JSON.                                                                                                         
                                                                                                                                                                                                                
Stampa: "<nome stampa>"                                                                                                                                                                                       
Esito: <esito>                                                                                                                                                                                                
Descrizione: <descrizione>                                                                                                                                                                                    
Problema segnalato dall'utente: <problema_comune>                                                                                                                                                             
Data creazione: <dd/MM/yyyy HH:mm>                                                                                                                                                                            
                                                                                                                                                                                                                
Materiali utilizzati:
- "<nome bobina>" (<materiale>), peso consumato: <peso>g

Rispondi SOLO con un oggetto JSON valido contenente i seguenti campi:
- "problema": descrizione del problema riscontrato
- "gravita": livello di gravita (es. Bassa, Media, Alta, Critica)
- "cause_possibili": elenco delle cause probabili
- "soluzione": soluzione consigliata per risolvere il problema
- "azioni_consigliate": elenco di azioni pratiche da eseguire
- "parametri_raccomandati": oggetto con i sottocampi:
    - "temperatura_ugello": temperatura consigliata per l'ugello
    - "temperatura_piatto": temperatura consigliata per il piatto
    - "velocita_stampa": velocita di stampa consigliata
    - "raffreddamento": impostazione raffreddamento consigliata
    - "adesione_piatto": consigli per l'adesione al piatto

I parametri devono essere coerenti con il materiale utilizzato (es. temperature diverse per PLA, ABS, PETG, TPU).
Non includere testo fuori dal JSON.
```
**Estensione del prompt nel ciclo di Reflection**
```text                                                                                                                                                                                                       
=== FEEDBACK DI REVISIONE ===
La risposta precedente non ha superato la validazione. Corriggi i seguenti errori:
- <errore 1 rilevato da DiagnosisValidator>
- <errore 2 rilevato da DiagnosisValidator>
Rispondi nuovamente SOLO con un oggetto JSON valido che corregga tutti i punti sopra.
Non includere testo fuori dal JSON.
```

## 4 Limiti noti dell'applicazione
1. **Uso di un singolo utente locale**: non sono presenti autenticazioni per multiutente, ruoli.
2. **Registrazione materiali**: è possibile registrare solo i materiali indicati e non altri.
3. **Gestione stampa**: dalla schermata Stampe non è possibile indicare un commento testuale associato alla stampa, non possono essere effettuate operazioni di modifica sulle stampe
4. **Validazione tecnica sul multi-materiale**: il `LlmDiagnosiService` valida la risposta dell'llm per la coerenza dei parametri solo in base all primo filamento passato, questo risulta giusto su stampe dove multifilamenti sono dello stesso materiale ma questo diventa molto poco accurato su stampe dove materiali sono diversi.
5. **Elenco problemi riscontrati**: non è possibile indicare un problema specifico al di fuori di quelli presenti nell'applicazione, l'idea era di mettere un textbox per far inserire all'utente il suo problema custom ma poi potevano essere riscontrati problemi di **prompt-injection** quindi ho è optato per problemi standard.
