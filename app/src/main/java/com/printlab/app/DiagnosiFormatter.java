package com.printlab.app;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.util.ArrayList;
import java.util.List;

/**
 * Formatta la risposta JSON della diagnosi LLM in nodi {@link Text} stilizzati
 * per un {@link TextFlow} JavaFX: chiavi principali in rosso grassetto,
 * sottovoci dei parametri evidenziate e testo normale in bianco separato da righe vuote.
 */
public final class DiagnosiFormatter {

    private DiagnosiFormatter() {
    }

    /**
     * Popola il {@link TextFlow} con la diagnosi formattata a partire dal JSON
     * restituito da {@code POST /api/diagnosis} (o salvato su {@code Stampa3D}).
     * Se il testo non è un JSON strutturato valido, viene mostrato come testo normale.
     */
    public static void popola(TextFlow flow, String jsonRisposta) {
        flow.getChildren().setAll(costruisciNodi(jsonRisposta));
    }

    /**
     * Mostra un messaggio di errore formattato (titolo rosso + dettaglio bianco).
     */
    public static void popolaErrore(TextFlow flow, String messaggio) {
        List<Text> nodi = new ArrayList<>();
        nodi.add(testo("ERRORE\n", "diagnosi-chiave"));
        nodi.add(testo(messaggio != null && !messaggio.isBlank()
                ? messaggio
                : "Impossibile completare la diagnosi.", "diagnosi-valore"));
        flow.getChildren().setAll(nodi);
    }

    /**
     * Mostra un messaggio informativo/placeholder (es. caricamento o stampa senza diagnosi).
     */
    public static void popolaPlaceholder(TextFlow flow, String messaggio) {
        flow.getChildren().setAll(testo(messaggio != null ? messaggio : "", "diagnosi-placeholder"));
    }

    /**
     * Costruisce la lista di nodi {@link Text} a partire dal JSON della diagnosi.
     * Metodo pubblico per facilitare anche gli unit test lato client.
     */
    public static List<Text> costruisciNodi(String jsonRisposta) {
        List<Text> nodi = new ArrayList<>();
        if (jsonRisposta == null || jsonRisposta.isBlank()) {
            nodi.add(testo("Nessuna diagnosi disponibile.", "diagnosi-placeholder"));
            return nodi;
        }

        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(jsonRisposta.trim());
            if (!parsed.isJsonObject()) {
                nodi.add(testo(jsonRisposta, "diagnosi-valore"));
                return nodi;
            }
            root = parsed.getAsJsonObject();
        } catch (Exception e) {
            nodi.add(testo(jsonRisposta, "diagnosi-valore"));
            return nodi;
        }

        // Se il JSON è un errore del backend {"errore": "..."}
        if (root.has("errore") && !root.has("problema")) {
            nodi.add(testo("ERRORE\n", "diagnosi-chiave"));
            nodi.add(testo(getString(root, "errore"), "diagnosi-valore"));
            return nodi;
        }

        boolean primoBlocco = true;

        // 1. PROBLEMA
        String problema = getString(root, "problema");
        if (!problema.isBlank()) {
            primoBlocco = aggiungiSeparatore(nodi, primoBlocco);
            nodi.add(testo("PROBLEMA\n", "diagnosi-chiave"));
            nodi.add(testo(problema, "diagnosi-valore"));
        }

        // 2. GRAVITÀ (con colore dinamico in base al livello)
        String gravita = getString(root, "gravita");
        if (!gravita.isBlank()) {
            primoBlocco = aggiungiSeparatore(nodi, primoBlocco);
            nodi.add(testo("GRAVITÀ\n", "diagnosi-chiave"));
            nodi.add(testo(gravita, classeGravita(gravita)));
        }

        // 3. CAUSE POSSIBILI
        List<String> cause = getStringList(root, "cause_possibili", "causePossibili");
        if (!cause.isEmpty()) {
            primoBlocco = aggiungiSeparatore(nodi, primoBlocco);
            nodi.add(testo("CAUSE POSSIBILI\n", "diagnosi-chiave"));
            aggiungiElenco(nodi, cause);
        }

        // 4. SOLUZIONE
        String soluzione = getString(root, "soluzione");
        if (!soluzione.isBlank()) {
            primoBlocco = aggiungiSeparatore(nodi, primoBlocco);
            nodi.add(testo("SOLUZIONE\n", "diagnosi-chiave"));
            nodi.add(testo(soluzione, "diagnosi-valore"));
        }

        // 5. AZIONI CONSIGLIATE
        List<String> azioni = getStringList(root, "azioni_consigliate", "azioniConsigliati", "azioniConsigliate");
        if (!azioni.isEmpty()) {
            primoBlocco = aggiungiSeparatore(nodi, primoBlocco);
            nodi.add(testo("AZIONI CONSIGLIATE\n", "diagnosi-chiave"));
            aggiungiElenco(nodi, azioni);
        }

        // 6. PARAMETRI RACCOMANDATI
        JsonObject parametri = getObject(root, "parametri_raccomandati", "parametriRaccomandati");
        if (parametri != null) {
            primoBlocco = aggiungiSeparatore(nodi, primoBlocco);
            nodi.add(testo("PARAMETRI RACCOMANDATI\n", "diagnosi-chiave"));
            aggiungiParametro(nodi, "Temperatura ugello",
                    getString(parametri, "temperatura_ugello", "temperaturaUgello"), false);
            aggiungiParametro(nodi, "Temperatura piatto",
                    getString(parametri, "temperatura_piatto", "temperaturaPiatto"), true);
            aggiungiParametro(nodi, "Velocità stampa",
                    getString(parametri, "velocita_stampa", "velocitaStampa"), true);
            aggiungiParametro(nodi, "Raffreddamento",
                    getString(parametri, "raffreddamento"), true);
            aggiungiParametro(nodi, "Adesione piatto",
                    getString(parametri, "adesione_piatto", "adesionePiatto"), true);
        }

        if (nodi.isEmpty()) {
            nodi.add(testo(jsonRisposta, "diagnosi-valore"));
        }

        return nodi;
    }

    private static boolean aggiungiSeparatore(List<Text> nodi, boolean primoBlocco) {
        if (!primoBlocco) {
            nodi.add(testo("\n\n", "diagnosi-valore"));
        }
        return false;
    }

    private static void aggiungiElenco(List<Text> nodi, List<String> elementi) {
        for (int i = 0; i < elementi.size(); i++) {
            String prefisso = (i == 0 ? "• " : "\n• ");
            nodi.add(testo(prefisso + elementi.get(i), "diagnosi-valore"));
        }
    }

    private static void aggiungiParametro(List<Text> nodi, String etichetta, String valore, boolean aCapoPrima) {
        if (valore == null || valore.isBlank()) {
            return;
        }
        if (aCapoPrima && !nodi.isEmpty() && !nodi.get(nodi.size() - 1).getText().endsWith("\n")) {
            nodi.add(testo("\n", "diagnosi-valore"));
        }
        nodi.add(testo("• " + etichetta + ": ", "diagnosi-sottochiave"));
        nodi.add(testo(valore, "diagnosi-valore"));
    }

    private static String classeGravita(String gravita) {
        String norm = gravita.trim().toLowerCase();
        if (norm.contains("bass")) {
            return "diagnosi-gravita-bassa";
        }
        if (norm.contains("medi")) {
            return "diagnosi-gravita-media";
        }
        if (norm.contains("alt") || norm.contains("critic")) {
            return "diagnosi-gravita-alta";
        }
        return "diagnosi-valore";
    }

    private static Text testo(String contenuto, String styleClass) {
        Text t = new Text(contenuto);
        t.getStyleClass().add(styleClass);
        return t;
    }

    private static String getString(JsonObject obj, String... chiavi) {
        for (String chiave : chiavi) {
            if (obj.has(chiave) && !obj.get(chiave).isJsonNull()) {
                JsonElement el = obj.get(chiave);
                if (el.isJsonPrimitive()) {
                    return el.getAsString().trim();
                }
            }
        }
        return "";
    }

    private static List<String> getStringList(JsonObject obj, String... chiavi) {
        List<String> lista = new ArrayList<>();
        for (String chiave : chiavi) {
            if (obj.has(chiave) && obj.get(chiave).isJsonArray()) {
                JsonArray arr = obj.getAsJsonArray(chiave);
                for (JsonElement el : arr) {
                    if (el != null && el.isJsonPrimitive()) {
                        String val = el.getAsString().trim();
                        if (!val.isBlank()) {
                            lista.add(val);
                        }
                    }
                }
                return lista;
            }
        }
        return lista;
    }

    private static JsonObject getObject(JsonObject obj, String... chiavi) {
        for (String chiave : chiavi) {
            if (obj.has(chiave) && obj.get(chiave).isJsonObject()) {
                return obj.getAsJsonObject(chiave);
            }
        }
        return null;
    }
}
