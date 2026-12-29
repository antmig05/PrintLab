package com.printlab.llm;

import com.printlab.llm.dto.DiagnosisResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test puro di {@link DiagnosisValidator} (Fase 10, task 10.2).
 * <p>
 * Nessun contesto Spring e nessuna connessione all'API NVIDIA LLM reale:
 * il validatore viene istanziato direttamente e nutrito con stringhe JSON
 * simulate per verificare schema, coerenza materiale e range fisici.
 * <p>
 * I nomi dei campi JSON rispettano esattamente quelli attesi dal validatore
 * (es. {@code azioni_consigliate}, {@code adesione_piatto}).
 */
class DiagnosisValidatorTest {

    private final DiagnosisValidator validator = new DiagnosisValidator();

    // ------------------------------------------------------------------
    // Fixture JSON con i nomi di campo esatti richiesti dal validatore
    // ------------------------------------------------------------------

    private String jsonPlaValido() {
        return """
{
  "problema": "Warping",
  "gravita": "Media",
  "cause_possibili": ["Piatto non livellato", "Aderenza insufficiente"],
  "soluzione": "Migliorare l'adesione del primo strato",
  "azioni_consigliate": ["Pulire il piatto con alcool isopropilico", "Usare brim"],
  "parametri_raccomandati": {
    "temperatura_ugello": "205°C",
    "temperatura_piatto": "55°C",
    "velocita_stampa": "60 mm/s",
    "raffreddamento": "30%",
    "adesione_piatto": "Brim"
  }
}
""";
    }

    private String jsonAbsValido() {
        return """
{
  "problema": "Warping",
  "gravita": "Alta",
  "cause_possibili": ["Raffreddamento troppo rapido", "Correnti d'aria"],
  "soluzione": "Stampare in camera chiusa",
  "azioni_consigliate": ["Usare coperchio", "Aumentare temperatura piatto"],
  "parametri_raccomandati": {
    "temperatura_ugello": "240°C",
    "temperatura_piatto": "100°C",
    "velocita_stampa": "40 mm/s",
    "raffreddamento": "0%",
    "adesione_piatto": "Lacca"
  }
}
""";
    }

    // ------------------------------------------------------------------
    // JSON valido per PLA e ABS: popolamento DiagnosisResponse
    // ------------------------------------------------------------------

    @Test
    void valida_jsonValidoPerPlaEPerAbs() {
        // PLA: ugello 205°C (range 190-220), piatto 55°C (range 50-60)
        DiagnosisValidator.DiagnosisValidationResult pla =
                validator.valida(jsonPlaValido(), "PLA");
        assertTrue(pla.isValido(), () -> "PLA deve essere valido, errori: " + pla.getErrori());
        DiagnosisResponse rPla = pla.getRisposta();
        assertNotNull(rPla);
        assertEquals("Warping", rPla.getProblema());
        assertEquals("Media", rPla.getGravita());
        assertEquals(2, rPla.getCausePossibili().size());
        assertEquals(2, rPla.getAzioniConsigliati().size());
        assertEquals("205°C", rPla.getParametriRaccomandati().getTemperaturaUgello());
        assertEquals("55°C", rPla.getParametriRaccomandati().getTemperaturaPiatto());
        assertEquals("Brim", rPla.getParametriRaccomandati().getAdesionePiatto());

        // ABS: ugello 240°C (range 220-250), piatto 100°C (range 90-110)
        DiagnosisValidator.DiagnosisValidationResult abs =
                validator.valida(jsonAbsValido(), "ABS");
        assertTrue(abs.isValido(), () -> "ABS deve essere valido, errori: " + abs.getErrori());
        DiagnosisResponse rAbs = abs.getRisposta();
        assertNotNull(rAbs);
        assertEquals("Alta", rAbs.getGravita());
        assertEquals("240°C", rAbs.getParametriRaccomandati().getTemperaturaUgello());
        assertEquals("100°C", rAbs.getParametriRaccomandati().getTemperaturaPiatto());
        assertEquals("Lacca", rAbs.getParametriRaccomandati().getAdesionePiatto());
    }

    // ------------------------------------------------------------------
    // Code fence markdown
    // ------------------------------------------------------------------

    @Test
    void valida_jsonRacchiusoInCodeFenceMarkdown() {
        String racchiuso = "```json\n" + jsonPlaValido() + "\n```";
        DiagnosisValidator.DiagnosisValidationResult risultato =
                validator.valida(racchiuso, "PLA");
        assertTrue(risultato.isValido(),
                () -> "JSON racchiuso in code fence deve essere valido, errori: " + risultato.getErrori());
        assertNotNull(risultato.getRisposta());
        assertEquals("205°C", risultato.getRisposta().getParametriRaccomandati().getTemperaturaUgello());
    }

    // ------------------------------------------------------------------
    // Input vuoti / malformati
    // ------------------------------------------------------------------

    @Test
    void valida_jsonVuotoOMalformatoNonValido() {
        assertFalse(validator.valida(null, "PLA").isValido());
        assertFalse(validator.valida("", "PLA").isValido());
        assertFalse(validator.valida("   ", "PLA").isValido());
        assertFalse(validator.valida("non e' un JSON", "PLA").isValido());
        assertFalse(validator.valida("{ \"problema\": \"Warping\"", "PLA").isValido());
    }

    // ------------------------------------------------------------------
    // Campo obbligatorio mancante / array vuoto
    // ------------------------------------------------------------------

    @Test
    void valida_campoObbligatorioMancanteOArrayVuotoNonValido() {
        // Senza "azioni_consigliate"
        String senzaAzioni = """
{
  "problema": "Warping",
  "gravita": "Media",
  "cause_possibili": ["Piatto non livellato"],
  "soluzione": "Migliorare l'adesione",
  "parametri_raccomandati": {
    "temperatura_ugello": "205°C",
    "temperatura_piatto": "55°C",
    "velocita_stampa": "60 mm/s",
    "raffreddamento": "30%",
    "adesione_piatto": "Brim"
  }
}
""";
        DiagnosisValidator.DiagnosisValidationResult r1 = validator.valida(senzaAzioni, "PLA");
        assertFalse(r1.isValido(), () -> "Manca azioni_consigliate, errori: " + r1.getErrori());
        assertTrue(r1.getErrori().stream().anyMatch(e -> e.contains("azioni_consigliate")));

        // "cause_possibili" array vuoto
        String causeVuote = """
{
  "problema": "Warping",
  "gravita": "Media",
  "cause_possibili": [],
  "soluzione": "Migliorare l'adesione",
  "azioni_consigliate": ["Pulire il piatto"],
  "parametri_raccomandati": {
    "temperatura_ugello": "205°C",
    "temperatura_piatto": "55°C",
    "velocita_stampa": "60 mm/s",
    "raffreddamento": "30%",
    "adesione_piatto": "Brim"
  }
}
""";
        DiagnosisValidator.DiagnosisValidationResult r2 = validator.valida(causeVuote, "PLA");
        assertFalse(r2.isValido(), () -> "Array cause_possibili vuoto deve essere invalido, errori: " + r2.getErrori());
        assertTrue(r2.getErrori().stream().anyMatch(e -> e.contains("cause_possibili")));
    }

    // ------------------------------------------------------------------
    // Sottocampo parametri mancante
    // ------------------------------------------------------------------

    @Test
    void valida_sottocampoParametriMancanteNonValido() {
        // Senza "adesione_piatto" in parametri_raccomandati
        String senzaAdesione = """
{
  "problema": "Warping",
  "gravita": "Media",
  "cause_possibili": ["Piatto non livellato"],
  "soluzione": "Migliorare l'adesione",
  "azioni_consigliate": ["Pulire il piatto"],
  "parametri_raccomandati": {
    "temperatura_ugello": "205°C",
    "temperatura_piatto": "55°C",
    "velocita_stampa": "60 mm/s",
    "raffreddamento": "30%"
  }
}
""";
        DiagnosisValidator.DiagnosisValidationResult risultato =
                validator.valida(senzaAdesione, "PLA");
        assertFalse(risultato.isValido(),
                () -> "Sottocampo adesione_piatto mancante, errori: " + risultato.getErrori());
        assertTrue(risultato.getErrori().stream().anyMatch(e -> e.contains("adesione_piatto")));
    }

    // ------------------------------------------------------------------
    // Temperature incoerenti col materiale
    // ------------------------------------------------------------------

    @Test
    void valida_temperatureIncoerentiConMaterialeNonValido() {
        // Temperature da ABS (245°C / 100°C) su stampa "PLA" -> non valido
        String absTemperatureSuPla = """
{
  "problema": "Warping",
  "gravita": "Media",
  "cause_possibili": ["Piatto non livellato"],
  "soluzione": "Migliorare l'adesione",
  "azioni_consigliate": ["Pulire il piatto"],
  "parametri_raccomandati": {
    "temperatura_ugello": "245°C",
    "temperatura_piatto": "100°C",
    "velocita_stampa": "60 mm/s",
    "raffreddamento": "30%",
    "adesione_piatto": "Brim"
  }
}
""";
        DiagnosisValidator.DiagnosisValidationResult risultato =
                validator.valida(absTemperatureSuPla, "PLA");
        assertFalse(risultato.isValido(),
                () -> "Temperature ABS su PLA devono essere invalide, errori: " + risultato.getErrori());
        assertTrue(risultato.getErrori().stream()
                .anyMatch(e -> e.toLowerCase().contains("temperatura ugello")));
        assertTrue(risultato.getErrori().stream()
                .anyMatch(e -> e.toLowerCase().contains("temperatura piatto")));
    }

    // ------------------------------------------------------------------
    // Valori fuori range fisico plausibile
    // ------------------------------------------------------------------

    @Test
    void valida_valoriFuoriRangeFisicoNonValido() {
        // Ugello 450°C -> fuori range fisico generico (150-300)
        String ugelloTroppoAlto = jsonPlaValido().replace("\"temperatura_ugello\": \"205°C\"",
                "\"temperatura_ugello\": \"450°C\"");
        DiagnosisValidator.DiagnosisValidationResult rUgello = validator.valida(ugelloTroppoAlto, "PLA");
        assertFalse(rUgello.isValido(), () -> "Ugello 450°C deve essere invalido, errori: " + rUgello.getErrori());

        // Velocita 500 mm/s -> fuori range fisico generico (10-200)
        String velocitaTroppoAlta = jsonPlaValido().replace("\"velocita_stampa\": \"60 mm/s\"",
                "\"velocita_stampa\": \"500 mm/s\"");
        DiagnosisValidator.DiagnosisValidationResult rVelocita = validator.valida(velocitaTroppoAlta, "PLA");
        assertFalse(rVelocita.isValido(), () -> "Velocita 500 mm/s deve essere invalida, errori: " + rVelocita.getErrori());
        assertTrue(rVelocita.getErrori().stream().anyMatch(e -> e.contains("range fisico plausibile")));
    }
}
