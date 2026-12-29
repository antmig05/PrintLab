package com.printlab.app;

import javafx.scene.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test per {@link DiagnosiFormatter#costruisciNodi(String)}.
 * <p>
 * Test puro JUnit 5: nessun backend, nessun LLM, nessun TestFX.
 */
class DiagnosiFormatterTest {

    @Test
    @DisplayName("JSON diagnosi valida: nodi per tutte le sezioni e classe CSS gravità bassa")
    void diagnosiValidaGeneraNodiSezioniEClasseBassa() {
        String json = """
            {
              "problema": "Warping",
              "gravita": "Bassa",
              "cause_possibili": ["Piattaforma non livellata", "Temperatura eccessiva"],
              "soluzione": "Livellare la piattaforma",
              "azioni_consigliate": ["Usare brim", "Aumentare adesione piatto"],
              "parametri_raccomandati": {
                "temperatura_ugello": "200-210°C",
                "temperatura_piatto": "50-60°C",
                "velocita_stampa": "50 mm/s",
                "raffreddamento": "30%",
                "adesione_piatto": "brim"
              }
            }
            """;

        List<Text> nodi = DiagnosiFormatter.costruisciNodi(json);
        assertFalse(nodi.isEmpty(), "deve restituire almeno un nodo");

        StringBuilder tutto = new StringBuilder();
        boolean gravitaBassa = false;
        for (Text t : nodi) {
            tutto.append(t.getText());
            if (t.getStyleClass().contains("diagnosi-gravita-bassa")) {
                gravitaBassa = true;
            }
        }

        String resa = tutto.toString();
        assertTrue(resa.contains("PROBLEMA"), "manca sezione PROBLEMA");
        assertTrue(resa.contains("Warping"), "manca valore problema");
        assertTrue(resa.contains("CAUSE POSSIBILI"), "manca sezione CAUSE POSSIBILI");
        assertTrue(resa.contains("SOLUZIONE"), "manca sezione SOLUZIONE");
        assertTrue(resa.contains("AZIONI CONSIGLIATE"), "manca sezione AZIONI CONSIGLIATE");
        assertTrue(resa.contains("PARAMETRI RACCOMANDATI"), "manca sezione PARAMETRI RACCOMANDATI");
        assertTrue(gravitaBassa, "manca la classe CSS diagnosi-gravita-bassa");
    }

    @Test
    @DisplayName("Gravità Media → classe CSS diagnosi-gravita-media")
    void gravitaMediaClasseMedia() {
        List<Text> nodi = DiagnosiFormatter.costruisciNodi("{\"gravita\":\"Media\"}");
        assertTrue(haClasse(nodi, "diagnosi-gravita-media"),
                "manca la classe CSS diagnosi-gravita-media");
    }

    @Test
    @DisplayName("Gravità Alta → classe CSS diagnosi-gravita-alta")
    void gravitaAltaClasseAlta() {
        List<Text> nodi = DiagnosiFormatter.costruisciNodi("{\"gravita\":\"Alta\"}");
        assertTrue(haClasse(nodi, "diagnosi-gravita-alta"),
                "manca la classe CSS diagnosi-gravita-alta");
    }

    @Test
    @DisplayName("Gravità Critica → classe CSS diagnosi-gravita-alta")
    void gravitaCriticaClasseAlta() {
        List<Text> nodi = DiagnosiFormatter.costruisciNodi("{\"gravita\":\"Critica\"}");
        assertTrue(haClasse(nodi, "diagnosi-gravita-alta"),
                "manca la classe CSS diagnosi-gravita-alta per gravità Critica");
    }

    @Test
    @DisplayName("JSON errore {\"errore\":\"...\"}: nodo ERRORE + testo errore")
    void jsonErroreMostraNodoErroreTesto() {
        String json = "{\"errore\":\"Servizio di diagnosi non configurato.\"}";

        List<Text> nodi = DiagnosiFormatter.costruisciNodi(json);

        assertEquals(2, nodi.size(), "deve esserci il nodo ERRORE e il nodo con il messaggio");
        assertEquals("ERRORE\n", nodi.get(0).getText(),
                "primo nodo deve essere l'intestazione ERRORE");
        assertEquals("Servizio di diagnosi non configurato.", nodi.get(1).getText(),
                "secondo nodo deve contenere il testo dell'errore");
        assertTrue(nodi.get(0).getStyleClass().contains("diagnosi-chiave"));
        assertTrue(nodi.get(1).getStyleClass().contains("diagnosi-valore"));
    }

    @Test
    @DisplayName("Testo non JSON: mostrato come testo semplice, nessuna eccezione")
    void testoNonJsonNessunaEccezione() {
        String nonJson = "ciao, questo non è un JSON valido";

        List<Text> nodi = DiagnosiFormatter.costruisciNodi(nonJson);

        assertEquals(1, nodi.size());
        assertEquals(nonJson, nodi.get(0).getText());
    }

    @Test
    @DisplayName("Stringa nulla: nessuna eccezione, nodo placeholder")
    void stringaNulaNessunaEccezione() {
        List<Text> nodi = DiagnosiFormatter.costruisciNodi(null);

        assertFalse(nodi.isEmpty());
        assertEquals("Nessuna diagnosi disponibile.", nodi.get(0).getText());
    }

    @Test
    @DisplayName("Stringa vuota e bianco: nessuna eccezione, nodo placeholder")
    void stringaVuotaNessunaEccezione() {
        List<Text> vuoto = DiagnosiFormatter.costruisciNodi("");
        assertFalse(vuoto.isEmpty());
        assertEquals("Nessuna diagnosi disponibile.", vuoto.get(0).getText());

        List<Text> bianco = DiagnosiFormatter.costruisciNodi("   ");
        assertFalse(bianco.isEmpty());
        assertEquals("Nessuna diagnosi disponibile.", bianco.get(0).getText());
    }

    @Test
    @DisplayName("JSON che non è un oggetto (array): mostrato come testo, nessuna eccezione")
    void jsonArrayNonOggettoNessunaEccezione() {
        List<Text> nodi = DiagnosiFormatter.costruisciNodi("[1, 2, 3]");

        assertEquals(1, nodi.size());
        assertEquals("[1, 2, 3]", nodi.get(0).getText());
    }

    private static boolean haClasse(List<Text> nodi, String classe) {
        for (Text t : nodi) {
            if (t.getStyleClass().contains(classe)) {
                return true;
            }
        }
        return false;
    }
}
