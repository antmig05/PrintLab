package com.printlab.llm;

import com.printlab.llm.dto.DiagnosisResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Generatore di risposta di fallback per il pattern Reflection (Task 6.4).
 * <p>
 * Quando il ciclo Generatore &rarr; Validatore esaurisce il numero massimo di
 * iterazioni senza ottenere una diagnosi valida, {@link DiagnosisFallback}
 * fornisce una risposta strutturata ma amichevole (RF-7), che indica all'utente
 * che la diagnosi automatica non è disponibile e suggerisce azioni alternative.
 * <p>
 * La risposta prodotta pu&ograve; essere salvata in {@code llm_diagnosis_json}
 * su {@link com.printlab.model.Stampa3D} oppure restituita direttamente
 * all'endpoint {@code POST /api/diagnosis}.
 *
 * @see DiagnosisReflectionLoop
 * @see DiagnosisResponse
 */
@Service
public class DiagnosisFallback {

    /**
     * Crea una diagnosi di fallback con messaggio amichevole localizzato in italiano.
     *
     * @param motivo motivo del fallback (es. "numero massimo di iterazioni raggiunto",
     *               "servizio LLM non disponibile", "risposta non valida dopo N tentativi")
     * @return {@link DiagnosisResponse} con campi popolati che descrivono l'impossibilit&agrave;
     *         di generare una diagnosi automatica e le azioni consigliate all'utente
     */
    public DiagnosisResponse generaFallback(String motivo) {
        DiagnosisResponse.ParametriRaccomandati parametri =
                new DiagnosisResponse.ParametriRaccomandati(
                        "non disponibile", "non disponibile",
                        "non disponibile", "non disponibile", "non disponibile"
                );

        return new DiagnosisResponse(
                "Diagnosi non disponibile",
                "Sconosciuta",
                List.of(
                        "Servizio di diagnosi LLM temporaneamente non disponibile.",
                        "Risposta dell'LLM non valida dopo " + massimoTentativi() + " tentativi."
                ),
                "Riprovare pi&ugrave; tardi o contattare l'assistenza.",
                List.of(
                        "Verificare la configurazione del servizio LLM NVIDIA (chiave API, URL, modello).",
                        "Riprovare la richiesta di diagnosi dalla schermata S1.",
                        "Se il problema persiste, contattare l'amministratore di sistema."
                ),
                parametri
        );
    }

    /**
     * Restituisce il numero massimo di tentativi del ciclo Reflection.
     */
    public int massimoTentativi() {
        return DiagnosisReflectionLoop.MAX_ITERAZIONI;
    }
}
