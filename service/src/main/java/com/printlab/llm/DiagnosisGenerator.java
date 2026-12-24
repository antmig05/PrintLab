package com.printlab.llm;

import com.printlab.llm.client.LlmClientException;
import com.printlab.llm.client.NvidiaLlmClient;
import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.StampaFilamento;
import com.printlab.repository.FilamentoRepository;
import com.printlab.repository.StampaFilamentoRepository;
import com.printlab.service.StampaService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generatore di diagnosi LLM per il pattern Reflection (Task 6.2).
 * <p>
 * Costruisce un prompt contestuale contenente i dati della stampa (nome, esito,
 * descrizione, problema comune, data) e i materiali delle bobine associate
 * (nome, materiale, peso consumato), poi lo invia all'API NVIDIA tramite
 * {@link NvidiaLlmClient}.
 * <p>
 * Restituisce il testo grezzo della risposta LLM (raw JSON string), che verrà
 * validato dal {@link com.printlab.llm.DiagnosisValidator} nel passo successivo
 * del ciclo Reflection.
 *
 * @see NvidiaLlmClient
 * @see com.printlab.llm.DiagnosisValidator
 */
@Service
public class DiagnosisGenerator {

    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final NvidiaLlmClient nvidiaLlmClient;
    private final StampaService stampaService;
    private final StampaFilamentoRepository stampaFilamentoRepository;
    private final FilamentoRepository filamentoRepository;

    public DiagnosisGenerator(NvidiaLlmClient nvidiaLlmClient,
                              StampaService stampaService,
                              StampaFilamentoRepository stampaFilamentoRepository,
                              FilamentoRepository filamentoRepository) {
        this.nvidiaLlmClient = nvidiaLlmClient;
        this.stampaService = stampaService;
        this.stampaFilamentoRepository = stampaFilamentoRepository;
        this.filamentoRepository = filamentoRepository;
    }

    /**
     * Costruisce il prompt contestuale per la diagnosi di una stampa 3D e lo invia
     * all'API NVIDIA LLM.
     *
     * @param stampaId       id della stampa da diagnosticare
     * @param problemaComune problema comune selezionato dall'utente (uno degli 8 valori RF-14)
     * @return testo della risposta LLM (raw JSON string da validare nel passo successivo)
     * @throws LlmClientException se la stampa non esiste o la chiamata all'API fallisce
     */
    public String generaDiagnosi(Long stampaId, String problemaComune) throws LlmClientException {
        return generaDiagnosi(stampaId, problemaComune, null);
    }

    /**
     * Costruisce il prompt contestuale per la diagnosi di una stampa 3D, includendo
     * eventuale feedback di correzione dal validatore, e lo invia all'API NVIDIA LLM.
     * <p>
     * Utilizzato dal ciclo Reflection (Task 6.4) per inviare al Generatore i campi
     * da correggere quando la validazione non supera i controlli.
     *
     * @param stampaId       id della stampa da diagnosticare
     * @param problemaComune problema comune selezionato dall'utente (uno degli 8 valori RF-14)
     * @param feedback       elenco di errori da correggere (pu&ograve; essere {@code null} o vuoto)
     * @return testo della risposta LLM (raw JSON string da validare nel passo successivo)
     * @throws LlmClientException se la stampa non esiste o la chiamata all'API fallisce
     */
    public String generaDiagnosi(Long stampaId, String problemaComune, List<String> feedback) throws LlmClientException {
        // 1. Recupero stampa dal database
        Stampa3D stampa = stampaService.trovaPerId(stampaId)
                .orElseThrow(() -> new LlmClientException("Stampa id " + stampaId + " non trovata."));

        // 2. Recupero bobine associate e relativi materiali
        List<StampaFilamento> associazioni = stampaFilamentoRepository.findByIdStampa(stampaId);
        List<String> dettagliMateriali = new ArrayList<>();
        for (StampaFilamento associazione : associazioni) {
            Filamento filamento = filamentoRepository.findById(associazione.getIdFilamento()).orElse(null);
            if (filamento != null) {
                Filamento f = filamento;
                String materiale = f.getMateriale() != null ? f.getMateriale().getEtichetta() : "sconosciuto";
                BigDecimal peso = associazione.getPesoConsumato() != null
                        ? associazione.getPesoConsumato()
                        : BigDecimal.ZERO;
                dettagliMateriali.add(
                        String.format("- \"%s\" (%s), peso consumato: %sg",
                                f.getNome(), materiale, peso)
                );
            }
        }

        // 3. Costruzione prompt contestuale (con feedback se presente)
        String prompt;
        if (feedback != null && !feedback.isEmpty()) {
            prompt = costruisciPromptConFeedback(stampa, problemaComune, dettagliMateriali, feedback);
        } else {
            prompt = costruisciPrompt(stampa, problemaComune, dettagliMateriali);
        }

        // 4. Chiamata all'API NVIDIA LLM
        return nvidiaLlmClient.generaDiagnosi(prompt);
    }

    /**
     * Costruisce il prompt in italiano da inviare all'LLM, includendo una sezione
     * con il feedback di correzione restituito dal validatore.
     *
     * @param stampa           stampa da diagnosticare
     * @param problemaComune   problema comune selezionato dall'utente
     * @param dettagliMateriali elenco di stringhe descrittive delle bobine usate
     * @param feedback         errori da correggere (non vuoto)
     * @return prompt completo con sezione di revisione
     */
    private String costruisciPromptConFeedback(Stampa3D stampa,
                                               String problemaComune,
                                               List<String> dettagliMateriali,
                                               List<String> feedback) {
        StringBuilder sb = new StringBuilder(costruisciPrompt(stampa, problemaComune, dettagliMateriali));
        sb.append("\n\n=== FEEDBACK DI REVISIONE ===\n");
        sb.append("La risposta precedente non ha superato la validazione. Corriggi i seguenti errori:\n");
        for (String errore : feedback) {
            sb.append("- ").append(errore).append("\n");
        }
        sb.append("Rispondi nuovamente SOLO con un oggetto JSON valido che corregga tutti i punti sopra.\n");
        sb.append("Non includere testo fuori dal JSON.");
        return sb.toString();
    }

    /**
     * Costruisce il prompt in italiano da inviare all'LLM.
     *
     * @param stampa           stampa da diagnosticare
     * @param problemaComune   problema comune selezionato dall'utente
     * @param dettagliMateriali elenco di stringhe descrittive delle bobine usate
     * @return prompt completo
     */
    private String costruisciPrompt(Stampa3D stampa,
                                    String problemaComune,
                                    List<String> dettagliMateriali) {
        StringBuilder sb = new StringBuilder();
        sb.append("Sei un esperto di stampa 3D. Analizza la seguente stampa e fornisci una diagnosi strutturata in JSON.\n\n");
        sb.append("Stampa: \"").append(stampa.getNome()).append("\"\n");
        sb.append("Esito: ").append(stampa.getEsito() != null ? stampa.getEsito() : "non specificato").append("\n");
        sb.append("Descrizione: ").append(stampa.getDescrizione() != null ? stampa.getDescrizione() : "(nessuna)").append("\n");
        sb.append("Problema segnalato dall'utente: ").append(problemaComune != null ? problemaComune : "non specificato").append("\n");
        sb.append("Data creazione: ").append(
                stampa.getDataCreazione() != null ? stampa.getDataCreazione().format(DATA_FORMATTER) : "non disponibile"
        ).append("\n\n");

        sb.append("Materiali utilizzati:\n");
        if (dettagliMateriali.isEmpty()) {
            sb.append("- Nessuna bobina associata\n");
        } else {
            for (String dettaglio : dettagliMateriali) {
                sb.append(dettaglio).append("\n");
            }
        }

        sb.append("\nRispondi SOLO con un oggetto JSON valido contenente i seguenti campi:\n");
        sb.append("- \"problema\": descrizione del problema riscontrato\n");
        sb.append("- \"gravita\": livello di gravita (es. Bassa, Media, Alta, Critica)\n");
        sb.append("- \"cause_possibili\": elenco delle cause probabili\n");
        sb.append("- \"soluzione\": soluzione consigliata per risolvere il problema\n");
        sb.append("- \"azioni_consigliate\": elenco di azioni pratiche da eseguire\n");
        sb.append("- \"parametri_raccomandati\": oggetto con i sottocampi:\n");
        sb.append("  - \"temperatura_ugello\": temperatura consigliata per l'ugello\n");
        sb.append("  - \"temperatura_piatto\": temperatura consigliata per il piatto\n");
        sb.append("  - \"velocita_stampa\": velocita di stampa consigliata\n");
        sb.append("  - \"raffreddamento\": impostazione raffreddamento consigliata\n");
        sb.append("  - \"adesione_piatto\": consigli per l'adesione al piatto\n");
        sb.append("\nI parametri devono essere coerenti con il materiale utilizzato ");
        sb.append("(es. temperature diverse per PLA, ABS, PETG, TPU).\n");
        sb.append("Non includere testo fuori dal JSON.");

        return sb.toString();
    }
}
