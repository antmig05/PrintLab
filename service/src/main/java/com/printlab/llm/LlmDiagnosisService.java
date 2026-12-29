package com.printlab.llm;

import com.google.gson.Gson;
import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.StampaFilamento;
import com.printlab.model.enums.ProblemaComune;
import com.printlab.llm.dto.DiagnosisResponse;
import com.printlab.repository.FilamentoRepository;
import com.printlab.repository.StampaFilamentoRepository;
import com.printlab.repository.StampaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Orchestratore del flusso di diagnosi LLM (Task 6.5).
 * <p>
 * Coordina l'intero ciclo Reflection per l'endpoint {@code POST /api/diagnosis}:
 * <ol>
 *   <li>recupera il materiale della stampa (per la validazione di coerenza);</li>
 *   <li>esegue {@link DiagnosisReflectionLoop} (Generatore &rarr; Validatore &rarr; Revisione);</li>
 *   <li>se la diagnosi &egrave; valida, salva il JSON in {@code llm_diagnosis_json} su {@link Stampa3D};</li>
 *   <li>restituisce la risposta strutturata ({@link DiagnosisResponse}) o il fallback amichevole (RF-7).</li>
 * </ol>
 * <p>
 * Nessuna connessione al modello NVIDIA reale viene eseguita durante i test automatizzati:
 * {@link NvidiaLlmClient} viene mockato (task 10.2).
 *
 * @see DiagnosisRequest
 * @see DiagnosisResponse
 * @see DiagnosisReflectionLoop
 * @see DiagnosisFallback
 */
@Service
@Transactional
public class LlmDiagnosisService {

    private final StampaRepository stampaRepository;
    private final StampaFilamentoRepository stampaFilamentoRepository;
    private final FilamentoRepository filamentoRepository;
    private final DiagnosisReflectionLoop reflectionLoop;
    private final Gson gson = new Gson();

    public LlmDiagnosisService(StampaRepository stampaRepository,
                               StampaFilamentoRepository stampaFilamentoRepository,
                               FilamentoRepository filamentoRepository,
                               DiagnosisReflectionLoop reflectionLoop) {
        this.stampaRepository = stampaRepository;
        this.stampaFilamentoRepository = stampaFilamentoRepository;
        this.filamentoRepository = filamentoRepository;
        this.reflectionLoop = reflectionLoop;
    }

    /**
     * Esegue l'intero flusso di diagnosi per una stampa.
     *
     * @param stampaId       id della stampa da diagnosticare (obbligatorio)
     * @param problemaComune problema comune selezionato dall'utente (uno degli 8 valori RF-14)
     * @return {@link DiagnosisResponse} con la diagnosi strutturata, o il fallback amichevole
     *         se il ciclo Reflection non produce una risposta valida dopo le iterazioni massime
     */
    @Transactional
    public DiagnosisResponse eseguiDiagnosi(Long stampaId, String problemaComune) {
        // 1. Recupero materiale per la validazione di coerenza (temperatura ugello/piatto)
        String materiale = recuperaMateriale(stampaId);

        // 2. Esecuzione ciclo Reflection: Generatore -> Validatore -> (eventuale revisione)
        DiagnosisValidator.DiagnosisValidationResult risultato =
                reflectionLoop.esegui(stampaId, problemaComune, materiale);

        DiagnosisResponse risposta = risultato.getRisposta();
        if (risposta == null) {
            // Salvaguardia: DiagnosisReflectionLoop dovrebbe sempre restituire una risposta
            // (valida o fallback), ma proteggiamo da null imprevisti.
            risposta = new DiagnosisFallback().generaFallback(
                    "Errore sconosciuto nella generazione della diagnosi.");
        }

        // 3. Salvataggio JSON su Stampa3D SOLO se la diagnosi e' valida:
        // evita di sovrascrivere nel database una diagnosi valida precedente
        // con una risposta di fallback.
        if (risultato.isValido() && stampaRepository.existsById(stampaId)) {
            Stampa3D stampa = stampaRepository.findById(stampaId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Stampa id " + stampaId + " non trovata durante il salvataggio della diagnosi."));
            stampa.setLlmDiagnosisJson(gson.toJson(risposta));
            // Aggiorna problema_comune solo se il valore e' un ProblemaComune valido
            ProblemaComune problema = parsareProblemaComune(problemaComune);
            if (problema != null) {
                stampa.setProblemaComune(problema);
            }
            stampaRepository.save(stampa);
        }

        return risposta;
    }

    /**
     * Converte una stringa in {@link ProblemaComune} se e' uno dei valori validi
     * (case-insensitive su etichetta o nome dell'enum).
     * Restituisce {@code null} se il valore non e' riconosciuto, senza lanciare eccezioni.
     *
     * @param valore stringa da convertire (puo' essere {@code null} o vuota)
     * @return l'enum corrispondente, o {@code null} se non valido
     */
    private ProblemaComune parsareProblemaComune(String valore) {
        if (valore == null || valore.isBlank()) {
            return null;
        }
        try {
            return ProblemaComune.daEtichetta(valore);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Recupera l'etichetta del materiale della prima bobina associata alla stampa,
     * usato dal validatore per verificare la coerenza dei parametri (es. PLA vs ABS).
     * Restituisce "Altro" se non ci sono associazioni o il materiale non &egrave; noto.
     *
     * @param stampaId id della stampa
     * @return etichetta del materiale (es. "PLA", "ABS", "PETG", "TPU", "Altro")
     */
    private String recuperaMateriale(Long stampaId) {
        List<StampaFilamento> associazioni = stampaFilamentoRepository.findByIdStampa(stampaId);
        if (associazioni.isEmpty()) {
            return "Altro";
        }
        Filamento filamento = filamentoRepository.findById(associazioni.get(0).getIdFilamento()).orElse(null);
        if (filamento == null || filamento.getMateriale() == null) {
            return "Altro";
        }
        return filamento.getMateriale().getEtichetta();
    }
}
