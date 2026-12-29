# PrintLab

Applicazione distribuita per la gestione di bobine di filamento per stampa 3D e il tracciamento delle stampe, composta da un servizio REST **Spring Boot** (`service/`) collegato a un database **MySQL** locale e da un'interfaccia desktop **JavaFX** (`app/`), con funzionalità di diagnosi assistita tramite modello linguistico **NVIDIA LLM**.

## Comandi

Avvio del servizio:
```bash
cd service && mvn spring-boot:run
```

Avvio dell'applicazione JavaFX:
```bash
cd app && mvn javafx:run
```

### Per unit test in entrambi i moduli

```bash
cd service && mvn test
```

```bash
cd app && mvn test
```

## Creazione del file `application.properties` per l'api-key

- Creare un file chiamato `application.properties` dentro la cartella `/service/config`, con all'interno `llm.api-key=...`
