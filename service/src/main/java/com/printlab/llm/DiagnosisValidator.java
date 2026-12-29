package com.printlab.llm;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.printlab.llm.dto.DiagnosisResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validatore/Critico della diagnosi LLM per il pattern Reflection (Task 6.3).
 * <p>
 * Verifica che la risposta grezza dell'LLM (raw JSON) sia:
 * <ul>
 *   <li>parsabile come oggetto JSON valido</li>
 *   <li>strutturalmente completa (tutti i campi richiesti presenti e non vuoti)</li>
 *   <li>coerente con il materiale del filamento usato (es. temperature PLA vs ABS)</li>
 *   <li>composta da valori fisici plausibili (range di temperatura, velocita, ecc.)</li>
 * </ul>
 * <p>
 * Il risultato e' un {@link DiagnosisValidationResult} che indica se la diagnosi e'
 * valida e, in caso negativo, elenca gli errori specifici da inviare come feedback
 * al Generatore nel ciclo di revisione (Task 6.4).
 *
 * @see DiagnosisGenerator
 * @see DiagnosisResponse
 */
@Service
public class DiagnosisValidator {

    private static final Pattern NUMERO_PATTERN = Pattern.compile("-?\\d+(?:\\.\\d+)?"); //llm potrebbe rispondere non con un numero esatto ma ad esempio 200-220 o 200°

    private static final String[] CAMPI_OBBLIGATORI = {
            "problema", "gravita", "soluzione",
            "cause_possibili", "azioni_consigliate", "parametri_raccomandati"
    };

    private static final String[] PARAMETRI_RACCOMANDATI = {
            "temperatura_ugello", "temperatura_piatto",
            "velocita_stampa", "raffreddamento", "adesione_piatto"
    };

    // Range fisici plausibili generici (indipendenti dal materiale)
    private static final double MIN_UGELLO_GENERICO = 150.0;
    private static final double MAX_UGELLO_GENERICO = 300.0;
    private static final double MIN_PIATTO_GENERICO = 0.0;
    private static final double MAX_PIATTO_GENERICO = 130.0;
    private static final double MIN_VELOCITA_GENERICA = 10.0;
    private static final double MAX_VELOCITA_GENERICA = 200.0;

    // Range di temperatura consigliati per materiale (ugello e piatto, in gradi Celsius)
    private static final class TemperaturaRange {
        final double min;
        final double max;

        TemperaturaRange(double min, double max) {
            this.min = min;
            this.max = max;
        }
    }

    private static final Map<String, TemperaturaRange> UGELLO_PER_MATERIALE = Map.of(
            "PLA", new TemperaturaRange(190, 220),
            "ABS", new TemperaturaRange(220, 250),
            "PETG", new TemperaturaRange(230, 250),
            "TPU", new TemperaturaRange(210, 230),
            "PVA", new TemperaturaRange(180, 220),
            "Altro", new TemperaturaRange(180, 260)
    );

    private static final Map<String, TemperaturaRange> PIATTO_PER_MATERIALE = Map.of(
            "PLA", new TemperaturaRange(50, 60),
            "ABS", new TemperaturaRange(90, 110),
            "PETG", new TemperaturaRange(70, 90),
            "TPU", new TemperaturaRange(40, 60),
            "PVA", new TemperaturaRange(50, 70),
            "Altro", new TemperaturaRange(40, 110)
    );

    private final Gson gson = new Gson();

    /**
     * Valida la risposta JSON dell'LLM e ne verifica la coerenza con il materiale.
     *
     * @param jsonRisposta testo grezzo restituito dall'LLM (raw JSON)
     * @param materiale    etichetta del materiale usato (es. "PLA", "ABS", "PETG", "TPU"),
     *                     puo' essere {@code null} se non noto
     * @return risultato della validazione con eventuale elenco errori e risposta parsata
     */
    public DiagnosisValidationResult valida(String jsonRisposta, String materiale) {
        List<String> errori = new ArrayList<>();

        // 1. Presenza e non vuoto del testo
        if (jsonRisposta == null || jsonRisposta.isBlank()) {
            errori.add("La risposta dell'LLM e' vuota o mancante.");
            return DiagnosisValidationResult.nonValido(errori);
        }

        // 2. Parsing JSON (dopo aver rimosso eventuali blocchi markdown
        // ```json / ``` che racchiudono la risposta dell'LLM)
        String jsonDaParsare = ripulisciCodiceMarkdown(jsonRisposta);
        JsonObject root;
        try {
            root = JsonParser.parseString(jsonDaParsare).getAsJsonObject();
        } catch (Exception e) {
            errori.add("La risposta dell'LLM non e' un oggetto JSON valido: " + e.getMessage());
            return DiagnosisValidationResult.nonValido(errori);
        }

        // 3. Schema: campi obbligatori presenti e non vuoti
        for (String campo : CAMPI_OBBLIGATORI) {
            if (!root.has(campo)) {
                errori.add("Campo JSON mancante: '" + campo + "'.");
                continue;
            }
            JsonElement valore = root.get(campo);
            if (valore == null || valore.isJsonNull()) {
                errori.add("Campo JSON nullo: '" + campo + "'.");
            } else if (valore.isJsonArray() && valore.getAsJsonArray().size() == 0) {
                errori.add("Campo JSON vuoto (array senza elementi): '" + campo + "'.");
            } else if (valore.isJsonPrimitive() && valore.getAsString().isBlank()) {
                errori.add("Campo JSON vuoto (stringa bianca): '" + campo + "'.");
            }
        }

        // 4. Sottocampi di parametri_raccomandati
        if (root.has("parametri_raccomandati")
                && !root.get("parametri_raccomandati").isJsonNull()
                && root.get("parametri_raccomandati").isJsonObject()) {
            JsonObject parametri = root.getAsJsonObject("parametri_raccomandati");
            for (String sottocampo : PARAMETRI_RACCOMANDATI) {
                if (sottocampo == null || !parametri.has(sottocampo)) {
                    errori.add("Sottocampo mancante in 'parametri_raccomandati': '" + sottocampo + "'.");
                } else {
                    JsonElement val = parametri.get(sottocampo);
                    if (val == null || val.isJsonNull()
                            || (val.isJsonPrimitive() && val.getAsString().isBlank())) {
                        errori.add("Sottocampo vuoto in 'parametri_raccomandati': '" + sottocampo + "'.");
                    }
                }
            }
        }

        // Se ci sono errori di schema, non proseguo con i controlli di merito
        if (!errori.isEmpty()) {
            return DiagnosisValidationResult.nonValido(errori);
        }

        // 5. Parsaggio in DiagnosisResponse (per eventuale riuso downstream)
        DiagnosisResponse risposta;
        try {
            risposta = gson.fromJson(jsonDaParsare, DiagnosisResponse.class);
        } catch (Exception e) {
            errori.add("Impossibile mappare la risposta in DiagnosisResponse: " + e.getMessage());
            return DiagnosisValidationResult.nonValido(errori);
        }

        // 6. Coerenza parametri vs materiale (temperatura ugello e piatto)
        validaCoerenzaMateriale(risposta, materiale, errori);

        // 7. Range fisici plausibili generici
        validaRangeFisici(risposta, errori);

        if (!errori.isEmpty()) {
            return DiagnosisValidationResult.nonValido(errori);
        }

        return DiagnosisValidationResult.valido(risposta);
    }

    /**
     * Verifica che temperatura ugello e piatto siano coerenti con il materiale dichiarato.
     * Se il materiale non e' riconosciuto, il controllo viene saltato (nessun errore aggiunto).
     */
    private void validaCoerenzaMateriale(DiagnosisResponse risposta, String materiale, List<String> errori) {
        if (materiale == null || materiale.isBlank()) {
            return;
        }
        DiagnosisResponse.ParametriRaccomandati p = risposta.getParametriRaccomandati();
        if (p == null) {
            return;
        }

        Optional<Double> ugello = estraiPrimoNumero(p.getTemperaturaUgello());
        Optional<Double> piatto = estraiPrimoNumero(p.getTemperaturaPiatto());

        TemperaturaRange rangeUgello = UGELLO_PER_MATERIALE.get(materiale.trim());
        TemperaturaRange rangePiatto = PIATTO_PER_MATERIALE.get(materiale.trim());

        if (rangeUgello != null && ugello.isPresent()
                && !isInRange(ugello.get(), rangeUgello.min, rangeUgello.max)) {
            errori.add(
                    "Temperatura ugello (" + ugello.get() + "°C) non coerente con il materiale '"
                            + materiale + "' (range consigliato: " + rangeUgello.min + "-" + rangeUgello.max + "°C).");
        }
        if (rangePiatto != null && piatto.isPresent()
                && !isInRange(piatto.get(), rangePiatto.min, rangePiatto.max)) {
            errori.add(
                    "Temperatura piatto (" + piatto.get() + "°C) non coerente con il materiale '"
                            + materiale + "' (range consigliato: " + rangePiatto.min + "-" + rangePiatto.max + "°C).");
        }

        // Se il materiale non e' mappato, non si puo' verificare la coerenza specifica: nessun errore.
    }

    /**
     * Verifica che i valori fisici rientrino in range di plausibilita' generici.
     */
    private void validaRangeFisici(DiagnosisResponse risposta, List<String> errori) {
        DiagnosisResponse.ParametriRaccomandati p = risposta.getParametriRaccomandati();
        if (p == null) {
            return;
        }

        Optional<Double> ugello = estraiPrimoNumero(p.getTemperaturaUgello());
        if (ugello.isPresent()
                && !isInRange(ugello.get(), MIN_UGELLO_GENERICO, MAX_UGELLO_GENERICO)) {
            errori.add("Temperatura ugello (" + ugello.get() + "°C) fuori dal range fisico plausibile ("
                    + MIN_UGELLO_GENERICO + "-" + MAX_UGELLO_GENERICO + "°C).");
        }

        Optional<Double> piatto = estraiPrimoNumero(p.getTemperaturaPiatto());
        if (piatto.isPresent()
                && !isInRange(piatto.get(), MIN_PIATTO_GENERICO, MAX_PIATTO_GENERICO)) {
            errori.add("Temperatura piatto (" + piatto.get() + "°C) fuori dal range fisico plausibile ("
                    + MIN_PIATTO_GENERICO + "-" + MAX_PIATTO_GENERICO + "°C).");
        }

        Optional<Double> velocita = estraiPrimoNumero(p.getVelocitaStampa());
        if (velocita.isPresent()
                && !isInRange(velocita.get(), MIN_VELOCITA_GENERICA, MAX_VELOCITA_GENERICA)) {
            errori.add("Velocita di stampa (" + velocita.get() + " mm/s) fuori dal range fisico plausibile ("
                    + MIN_VELOCITA_GENERICA + "-" + MAX_VELOCITA_GENERICA + " mm/s).");
        }
    }

    /**
     * Estrae il primo numero presente in una stringa (es. "200-220°C" -> 200.0).
     */
    private Optional<Double> estraiPrimoNumero(String testo) {
        if (testo == null || testo.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = NUMERO_PATTERN.matcher(testo);
        if (matcher.find()) {
            return Optional.of(Double.parseDouble(matcher.group()));
        }
        return Optional.empty();
    }

    private static boolean isInRange(double valore, double min, double max) {
        return valore >= min && valore <= max;
    }

    /**
     * Rimuove eventuali blocchi di codice markdown (es. {@code ```json ... ```}
     * o {@code ``` ... ```}) che racchiudono la risposta dell'LLM, restituendo
     * solo il testo JSON interno. Se il testo non e' racchiuso in code fence,
     * viene restituito trimmato inalterato.
     */
    private static String ripulisciCodiceMarkdown(String testo) {
        String s = testo.trim();
        if (s.startsWith("```")) {
            int fine = s.lastIndexOf("```");
            if (fine > 3) {
                s = s.substring(3, fine).trim();
                // Rimuove l'eventuale etichetta del linguaggio sulla prima riga (es. "json")
                int aCapo = s.indexOf('\n');
                if (aCapo > 0) {
                    String primaRiga = s.substring(0, aCapo).trim().toLowerCase();
                    if ("json".equals(primaRiga) || primaRiga.isEmpty()) {
                        s = s.substring(aCapo + 1).trim();
                    }
                }
            }
        }
        return s;
    }

    /**
     * Esito della validazione: {@code valido} se la risposta supera tutti i controlli,
     * altrimenti {@code errori} contiene i messaggi da inviare come feedback al
     * Generatore nel ciclo Reflection.
     */
    public static class DiagnosisValidationResult {

        private final boolean valido;
        private final List<String> errori;
        private final DiagnosisResponse risposta;

        private DiagnosisValidationResult(boolean valido, List<String> errori, DiagnosisResponse risposta) {
            this.valido = valido;
            this.errori = errori != null ? errori : new ArrayList<>();
            this.risposta = risposta;
        }

        public static DiagnosisValidationResult valido(DiagnosisResponse risposta) {
            return new DiagnosisValidationResult(true, new ArrayList<>(), risposta);
        }

        public static DiagnosisValidationResult nonValido(List<String> errori) {
            return new DiagnosisValidationResult(false, errori, null);
        }

        /**
         * Crea un risultato non valido che contiene comunque una risposta di fallback
         * (es. quando sono state esaurite le iterazioni del ciclo Reflection).
         */
        public static DiagnosisValidationResult nonValido(List<String> errori, DiagnosisResponse risposta) {
            return new DiagnosisValidationResult(false, errori, risposta);
        }

        public boolean isValido() {
            return valido;
        }

        public List<String> getErrori() {
            return errori;
        }

        public DiagnosisResponse getRisposta() {
            return risposta;
        }

        @Override
        public String toString() {
            return "DiagnosisValidationResult{valido=" + valido + ", errori=" + errori + '}';
        }
    }
}
