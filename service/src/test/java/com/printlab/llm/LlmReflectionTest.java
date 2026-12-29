package com.printlab.llm;

import com.printlab.facade.PrintLabFacade;
import com.printlab.llm.client.LlmClientException;
import com.printlab.llm.client.NvidiaLlmClient;
import com.printlab.llm.dto.DiagnosisResponse;
import com.printlab.model.Stampa3D;
import com.printlab.model.enums.ProblemaComune;
import com.printlab.repository.StampaRepository;
import com.printlab.service.ServiceApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Test del pattern Reflection LLM (Fase 10, task 10.2).
 * <p>
 * {@link NvidiaLlmClient} e' mockato con {@link MockitoBean}: nessuna
 * connessione all'API NVIDIA LLM reale. Le stampe vengono recuperate per
 * nome (mai ID hardcodati) perché la sequenza IDENTITY di H2 e' imprevedibile.
 * <p>
 * Copre il ciclo Generatore -> Validatore -> Revisione (max 3 iterazioni) e
 * il fallback amichevole RF-7 quando la validazione fallisce.
 */
@SpringBootTest(classes = ServiceApplication.class)
class LlmReflectionTest {

    @Autowired
    private PrintLabFacade printLabFacade;

    @Autowired
    private StampaRepository stampaRepository;

    @Autowired
    private LlmDiagnosisService llmDiagnosisService;

    @MockitoBean
    private NvidiaLlmClient nvidiaLlmClient;

    @BeforeEach
    void resetDb() {
        printLabFacade.inizializzaDatabaseManuale();
    }

    private Long idStampa(String nome) {
        return stampaRepository.findByNomeIgnoreCase(nome)
                .orElseThrow(() -> new IllegalArgumentException("Stampa non trovata: " + nome))
                .getId();
    }

    // ------------------------------------------------------------------
    // Fixture JSON restituite dal client LLM mockato
    // ------------------------------------------------------------------

    private static final String JSON_PETG_VALIDO = """
{
  "problema": "Warping",
  "gravita": "Media",
  "cause_possibili": ["Piatto non livellato", "Aderenza insufficiente"],
  "soluzione": "Migliorare l'adesione del primo strato",
  "azioni_consigliate": ["Pulire il piatto con alcool isopropilico", "Usare brim"],
  "parametri_raccomandati": {
    "temperatura_ugello": "240°C",
    "temperatura_piatto": "80°C",
    "velocita_stampa": "50 mm/s",
    "raffreddamento": "30%",
    "adesione_piatto": "Brim"
  }
}
""";

    private static final String JSON_PETG_TEMPERATURE_ERRATE = """
{
  "problema": "Warping",
  "gravita": "Media",
  "cause_possibili": ["Piatto non livellato"],
  "soluzione": "Migliorare l'adesione",
  "azioni_consigliate": ["Pulire il piatto"],
  "parametri_raccomandati": {
    "temperatura_ugello": "195°C",
    "temperatura_piatto": "50°C",
    "velocita_stampa": "50 mm/s",
    "raffreddamento": "30%",
    "adesione_piatto": "Brim"
  }
}
""";

    // ------------------------------------------------------------------
    // Diagnosi valida al primo tentativo: salvata su Stampa3D
    // ------------------------------------------------------------------

    @Test
    void ca5_3_diagnosiLlmValidaAlPrimoTentativoSalvataSuStampa() {
        // "Vaso geometrico" usa bobine PETG -> ugello 240/piatto 80 coerenti
        Long stampaId = idStampa("Vaso geometrico");
        given(nvidiaLlmClient.generaDiagnosi(anyString())).willReturn(JSON_PETG_VALIDO);

        DiagnosisResponse risposta = llmDiagnosisService.eseguiDiagnosi(stampaId, "Warping");

        assertNotNull(risposta);
        assertEquals("Warping", risposta.getProblema());
        assertEquals("240°C", risposta.getParametriRaccomandati().getTemperaturaUgello());
        assertEquals("80°C", risposta.getParametriRaccomandati().getTemperaturaPiatto());

        // Una sola invocazione al client LLM (diagnosi valida al primo tentativo)
        verify(nvidiaLlmClient, times(1)).generaDiagnosi(anyString());

        // Diagnosi salvata su Stampa3D e problemaComune aggiornato
        Stampa3D stampa = stampaRepository.findById(stampaId).orElseThrow();
        assertNotNull(stampa.getLlmDiagnosisJson());
        assertEquals(ProblemaComune.WARPING, stampa.getProblemaComune());
    }

    // ------------------------------------------------------------------
    // Primo tentativo invalido, corretto al secondo con feedback
    // ------------------------------------------------------------------

    @Test
    void reflection_primoTentativoInvalidoCorrettoAlSecondoConFeedback() {
        // "Vaso geometrico" usa bobine PETG: 195°C/50°C non coerenti (range PETG 230-250 / 70-90)
        Long stampaId = idStampa("Vaso geometrico");
        given(nvidiaLlmClient.generaDiagnosi(anyString()))
                .willReturn(JSON_PETG_TEMPERATURE_ERRATE, JSON_PETG_VALIDO);

        DiagnosisResponse risposta = llmDiagnosisService.eseguiDiagnosi(stampaId, "Warping");

        assertNotNull(risposta);
        assertEquals("240°C", risposta.getParametriRaccomandati().getTemperaturaUgello());
        assertEquals("80°C", risposta.getParametriRaccomandati().getTemperaturaPiatto());

        // Due invocazioni: 1^ invalida + 2^ corretta dopo revisione
        verify(nvidiaLlmClient, times(2)).generaDiagnosi(anyString());

        // Il secondo prompt contiene il feedback di revisione per il Generatore
        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(nvidiaLlmClient, times(2)).generaDiagnosi(promptCaptor.capture());
        assertTrue(promptCaptor.getAllValues().get(1).contains("FEEDBACK DI REVISIONE"));

        // Diagnosi salvata su Stampa3D
        Stampa3D stampa = stampaRepository.findById(stampaId).orElseThrow();
        assertNotNull(stampa.getLlmDiagnosisJson());
        assertEquals(ProblemaComune.WARPING, stampa.getProblemaComune());
    }

    // ------------------------------------------------------------------
    // Esaurite tre iterazioni: fallback RF-7, niente salvataggio sul DB
    // ------------------------------------------------------------------

    @Test
    void reflection_esauriteTreIterazioniRestituisceFallbackRF7() {
        Long stampaId = idStampa("Vaso geometrico");
        // Il client LLM restituisce sempre JSON invalido
        given(nvidiaLlmClient.generaDiagnosi(anyString()))
                .willReturn("questa non e' una risposta JSON valida");

        DiagnosisResponse risposta = llmDiagnosisService.eseguiDiagnosi(stampaId, "Warping");

        assertNotNull(risposta);
        assertEquals("Diagnosi non disponibile", risposta.getProblema());
        assertEquals("Sconosciuta", risposta.getGravita());

        // Esaurite le 3 iterazioni massime del ciclo Reflection
        verify(nvidiaLlmClient, times(3)).generaDiagnosi(anyString());

        // Il fallback non sovrascrive llm_diagnosis_json nel database
        Stampa3D stampa = stampaRepository.findById(stampaId).orElseThrow();
        assertNull(stampa.getLlmDiagnosisJson());
    }

    // ------------------------------------------------------------------
    // Eccezione del client LLM: fallback immediato senza crash
    // ------------------------------------------------------------------

    @Test
    void reflection_eccezioneClientLlmRestituisceFallbackImmediato() {
        Long stampaId = idStampa("Vaso geometrico");
        given(nvidiaLlmClient.generaDiagnosi(anyString()))
                .willThrow(new LlmClientException("Servizio LLM non raggiungibile"));

        DiagnosisResponse risposta = llmDiagnosisService.eseguiDiagnosi(stampaId, "Warping");

        assertNotNull(risposta);
        assertEquals("Diagnosi non disponibile", risposta.getProblema());
        assertEquals("Sconosciuta", risposta.getGravita());

        // Una sola invocazione: fallback immediato senza retry
        verify(nvidiaLlmClient, times(1)).generaDiagnosi(anyString());

        // Nessun salvataggio sul database
        Stampa3D stampa = stampaRepository.findById(stampaId).orElseThrow();
        assertNull(stampa.getLlmDiagnosisJson());
    }
}
