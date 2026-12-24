package com.printlab.llm;

import com.printlab.llm.client.LlmClientException;
import com.printlab.llm.dto.DiagnosisResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Ciclo di revisione (Reflection Loop) per la diagnosi LLM (Task 6.4).
 * <p>
 * Coordina l'esecuzione sequenziale:
 * <ol>
 *   <li><b>Generatore</b> ({@link DiagnosisGenerator}): costruisce il prompt e chiama l'API NVIDIA</li>
 *   <li><b>Validatore</b> ({@link DiagnosisValidator}): verifica schema JSON, coerenza materiale
 *       e range fisici plausibili</li>
 *   <li><b>Revisione</b>: se non valido, invia il feedback degli errori al Generatore e ripete</li>
 * </ol>
 * Il ciclo si ferma dopo al massimo {@link #MAX_ITERAZIONI} iterazioni. Se la diagnosi non
 * risulta valida, viene invocato {@link DiagnosisFallback} per restituire una risposta
 * amichevole all'utente (RF-7).
 *
 * @see DiagnosisGenerator
 * @see DiagnosisValidator
 * @see DiagnosisFallback
 */
@Service
public class DiagnosisReflectionLoop {

    /** Numero massimo di iterazioni del ciclo Generatore &rarr; Validatore. */
    public static final int MAX_ITERAZIONI = 3;

    private final DiagnosisGenerator diagnosisGenerator;
    private final DiagnosisValidator diagnosisValidator;
    private final DiagnosisFallback diagnosisFallback;

    public DiagnosisReflectionLoop(DiagnosisGenerator diagnosisGenerator,
                                   DiagnosisValidator diagnosisValidator,
                                   DiagnosisFallback diagnosisFallback) {
        this.diagnosisGenerator = diagnosisGenerator;
        this.diagnosisValidator = diagnosisValidator;
        this.diagnosisFallback = diagnosisFallback;
    }

    /**
     * Esegue il ciclo Reflection completo per una stampa.
     *
     * @param stampaId       id della stampa da diagnosticare
     * @param problemaComune problema comune selezionato dall'utente (uno degli 8 valori RF-14)
     * @param materiale      etichetta del materiale usato (es. "PLA", "ABS", ...),
     *                       pu&ograve; essere {@code null} se non noto
     * @return risultato della validazione: {@code valido} se la diagnosi supera tutti i
     *         controlli, altrimenti contiene gli errori e, se esaurite le iterazioni,
     *         una risposta di fallback generata da {@link DiagnosisFallback}
     */
    public DiagnosisValidator.DiagnosisValidationResult esegui(Long stampaId,
                                                               String problemaComune,
                                                               String materiale) {
        List<String> feedback = new ArrayList<>();

        for (int tentativo = 1; tentativo <= MAX_ITERAZIONI; tentativo++) {
            String jsonRisposta;
            try {
                if (feedback.isEmpty()) {
                    // Prima iterazione: chiamata senza feedback
                    jsonRisposta = diagnosisGenerator.generaDiagnosi(stampaId, problemaComune);
                } else {
                    // Iterazioni successive: invio feedback specifico al Generatore
                    jsonRisposta = diagnosisGenerator.generaDiagnosi(stampaId, problemaComune, feedback);
                }
            } catch (LlmClientException e) {
                // Errore di comunicazione con l'LLM: non ha senso ripetere, fallback immediato
                return erroreGeneratoreConFallback(e.getMessage());
            }

            DiagnosisValidator.DiagnosisValidationResult risultato =
                    diagnosisValidator.valida(jsonRisposta, materiale);

            if (risultato.isValido()) {
                return risultato; // Diagnosi valida: esco subito
            }

            // Non valido: preparo feedback per il prossimo ciclo
            feedback = new ArrayList<>(risultato.getErrori());
        }

        // Esaurite tutte le iterazioni senza successo: fallback amichevole (RF-7)
        DiagnosisResponse rispostaFallback =
                diagnosisFallback.generaFallback("Numero massimo di " + MAX_ITERAZIONI + " iterazioni raggiunto.");
        List<String> erroriFinali = new ArrayList<>();
        erroriFinali.add("Validazione fallita dopo " + MAX_ITERAZIONI + " tentativi.");
        erroriFinali.addAll(feedback);

        return DiagnosisValidator.DiagnosisValidationResult.nonValido(erroriFinali, rispostaFallback);
    }

    /**
     * Costruisce un risultato di errore con fallback immediato quando il Generatore
     * lancia un'eccezione (es. LLM non raggiungibile).
     */
    private DiagnosisValidator.DiagnosisValidationResult erroreGeneratoreConFallback(String errore) {
        DiagnosisResponse rispostaFallback =
                diagnosisFallback.generaFallback("Errore del generatore LLM: " + errore);
        List<String> errori = new ArrayList<>();
        errori.add("Errore durante la generazione della diagnosi: " + errore);
        return DiagnosisValidator.DiagnosisValidationResult.nonValido(errori, rispostaFallback);
    }
}
