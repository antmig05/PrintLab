package com.printlab.service;

import com.printlab.facade.PrintLabFacade;
import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.enums.EsitoStampa;
import com.printlab.model.enums.Materiale;
import com.printlab.repository.FilamentoRepository;
import com.printlab.repository.StampaFilamentoRepository;
import com.printlab.repository.StampaRepository;
import com.printlab.repository.dto.ConsumoMaterialeDto;
import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test di servizio su database H2 in memoria (Fase 10, task 10.1-10.3).
 * Copre: inizializzazione (RF-15), CRUD filamenti (RF-1, RF-8, RF-9),
 * regole di business RB-1..RB-4, filtri stampe (RF-10), consumo materiale (RB-5)
 * e percentuale utilizzo (RB-6). Nessuna connessione LLM reale.
 * <p>
 * Gli ID vengono recuperati per nome (e non hardcodati) perché la sequenza
 * IDENTITY di H2 non si resetta tra un {@code deleteAllInBatch} e il successivo.
 */
@SpringBootTest(classes = ServiceApplication.class)
class PrintLabServiceTest {

    @Autowired
    private PrintLabFacade printLabFacade;
    @Autowired
    private FilamentoRepository filamentoRepository;
    @Autowired
    private StampaRepository stampaRepository;
    @Autowired
    private StampaFilamentoRepository stampaFilamentoRepository;

    private static final LocalDateTime ORA = LocalDateTime.of(2026, 12, 29, 10, 0);

    @BeforeEach
    void resetDb() {
        // Ogni test parte dai dati iniziali (modalit\u00e0 manuale = reset completo)
        printLabFacade.inizializzaDatabaseManuale();
    }

    // ------------------------------------------------------------
    // Helpers: i nomi sono stabili, gli ID generati da H2 no
    // ------------------------------------------------------------

    private Long filamentoId(String nome) {
        return filamentoRepository.findByNomeIgnoreCase(nome)
                .orElseThrow(() -> new IllegalArgumentException("Filamento non trovato: " + nome)).getId();
    }

    private static void assertDecimale(BigDecimal atteso, BigDecimal effettivo) {
        assertNotNull(effettivo);
        assertEquals(0, effettivo.compareTo(atteso));
    }

    private Filamento nuovoFilamento(String nome, Materiale materiale, BigDecimal peso) {
        return new Filamento(null, nome, "Marca Test", "Colore", materiale,
                peso, peso, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("100"), ORA, ORA);
    }

    private Stampa3D nuovaStampa(String nome, EsitoStampa esito) {
        return new Stampa3D(null, nome, esito, "descrizione", ORA,
                null, null, BigDecimal.ZERO);
    }

    // ------------------------------------------------------------
    // RF-15: inizializzazione automatica vs manuale
    // ------------------------------------------------------------

    @Test
    void rf15_inizializzaSuDbVuotoPopola13Bobine12Stampe25Associazioni() {
        stampaFilamentoRepository.deleteAllInBatch();
        stampaRepository.deleteAllInBatch();
        filamentoRepository.deleteAllInBatch();
        assertEquals(0, filamentoRepository.count());

        Map<String, Integer> result = printLabFacade.inizializzaDatabase();

        assertEquals(13, result.get("bobine"));
        assertEquals(12, result.get("stampe"));
        assertEquals(25, stampaFilamentoRepository.count());
    }

    @Test
    void rf15_inizializzaAutomaticaNonSovrascriveBobinaAggiuntaDallUtente() {
        // DB gi\u00e0 popolato: inizializzaDatabase() deve lasciare invariati i dati
        Filamento nuova = nuovoFilamento("PLA Prova Utente", Materiale.PLA, new BigDecimal("1000"));
        printLabFacade.salvaFilamento(nuova);
        assertEquals(14, filamentoRepository.count());

        Map<String, Integer> result = printLabFacade.inizializzaDatabase();

        assertEquals(14, result.get("bobine")); // non torna a 13
        assertTrue(filamentoRepository.findByNomeIgnoreCase("PLA Prova Utente").isPresent());
    }

    @Test
    void rf15_inizializzaManualeCancellaModificheERicaricaDatiIniziali() {
        Filamento nuova = nuovoFilamento("PLA Prova Utente", Materiale.PLA, new BigDecimal("1000"));
        printLabFacade.salvaFilamento(nuova);
        assertEquals(14, filamentoRepository.count());

        Map<String, Integer> result = printLabFacade.inizializzaDatabaseManuale();

        assertEquals(13, result.get("bobine"));
        assertEquals(12, result.get("stampe"));
        assertEquals(25, stampaFilamentoRepository.count());
        assertFalse(filamentoRepository.findByNomeIgnoreCase("PLA Prova Utente").isPresent());
    }

    // ------------------------------------------------------------
    // RF-1, RF-8, RF-9: CRUD filamenti
    // ------------------------------------------------------------

    @Test
    void rf1_creazioneFilamentoValidaConSogliaDefault() {
        Filamento creato = printLabFacade.salvaFilamento(nuovoFilamento("PLA Nuova", Materiale.PLA,
                new BigDecimal("1000")));

        assertNotNull(creato.getId());
        assertEquals("PLA Nuova", creato.getNome());
        assertDecimale(new BigDecimal("100"), creato.getSogliaAllarme()); // default 100g (RB-4)
        assertDecimale(new BigDecimal("1000"), creato.getPesoResiduo());
        assertDecimale(BigDecimal.ZERO, creato.getPesoConsumatoTotale());
        assertDecimale(BigDecimal.ZERO, creato.getPercentualeUtilizzo());
        assertNotNull(creato.getDataCreazione());
    }

    @Test
    void rf8_nomeDuplicatoRifiutato() {
        Filamento duplicato = nuovoFilamento("PLA Bianco", Materiale.PLA, new BigDecimal("500"));
        assertThrows(IllegalArgumentException.class,
                () -> printLabFacade.salvaFilamento(duplicato));
    }

    @Test
    void rf1_pesoNonPositivoRifiutato() {
        Filamento senzaPeso = nuovoFilamento("PX", Materiale.PLA, BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class,
                () -> printLabFacade.salvaFilamento(senzaPeso));
    }

    @Test
    void rf8_aggiornamentoCampiEsistenti() {
        Long id = filamentoId("PLA Bianco");
        Filamento daAggiornare = new Filamento(
                id, "PLA Bianco Modificato", "eSun", "Giallo", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("610"),
                new BigDecimal("390"), new BigDecimal("39.00"),
                new BigDecimal("50"), ORA, ORA);
        Filamento aggiornato = printLabFacade.aggiornaFilamento(id, daAggiornare);

        assertEquals("PLA Bianco Modificato", aggiornato.getNome());
        assertDecimale(new BigDecimal("50"), aggiornato.getSogliaAllarme());

        Filamento dalDb = filamentoRepository.findById(id).orElseThrow();
        assertEquals("PLA Bianco Modificato", dalDb.getNome());
        assertDecimale(new BigDecimal("50"), dalDb.getSogliaAllarme());
    }

    @Test
    void rf9_eliminazioneConsentitaSenzaStampeNegliUltimi30Giorni() {
        // filamento "PETG Nero" usato solo nella stampa 12 del 2026-03-26 (> 30 giorni fa)
        Long id = filamentoId("PETG Nero");
        boolean eliminato = printLabFacade.eliminaBobina(id);
        assertTrue(eliminato);
        assertFalse(filamentoRepository.existsById(id));
    }

    @Test
    void rf9_eliminazioneBloccataSeStampaNegliUltimi30Giorni() {
        // Registra una stampa che usa il filamento "PLA Bianco" "ora" (dati iniziali: residuo 610)
        Long idFilamento = filamentoId("PLA Bianco");
        Stampa3D stampa = nuovaStampa("Stampa Prova", EsitoStampa.SUCCESSO);
        List<ValidationContext.FilamentoConsumo> consumi = List.of(
                new ValidationContext.FilamentoConsumo(idFilamento, new BigDecimal("10")));
        printLabFacade.salvaStampa(stampa, consumi);

        boolean eliminato = printLabFacade.eliminaBobina(idFilamento);
        assertFalse(eliminato);
        assertTrue(filamentoRepository.existsById(idFilamento));
    }

    // ------------------------------------------------------------
    // RB-1, RB-2, RB-3, RB-4: stampe multi-bobina
    // ------------------------------------------------------------

    @Test
    void rb1_ca5_2_salvataggioStampaMultiBobinaAggiornaResidui() {
        Long idA = filamentoId("PLA Bianco"); // residuo 610, consumato 390
        Long idB = filamentoId("PLA Nero");   // residuo 910, consumato 90
        Stampa3D stampa = nuovaStampa("Stampa Multi", EsitoStampa.SUCCESSO);
        List<ValidationContext.FilamentoConsumo> consumi = List.of(
                new ValidationContext.FilamentoConsumo(idA, new BigDecimal("100")),
                new ValidationContext.FilamentoConsumo(idB, new BigDecimal("50")));
        Stampa3D salvata = printLabFacade.salvaStampa(stampa, consumi);

        assertNotNull(salvata.getId());
        assertDecimale(new BigDecimal("150"), salvata.getConsumoTotaleFilamento());

        Filamento f1 = filamentoRepository.findById(idA).orElseThrow();
        assertDecimale(new BigDecimal("510"), f1.getPesoResiduo()); // 610 - 100
        assertDecimale(new BigDecimal("490"), f1.getPesoConsumatoTotale()); // 390 + 100
        assertDecimale(new BigDecimal("49.00"), f1.getPercentualeUtilizzo());

        Filamento f2 = filamentoRepository.findById(idB).orElseThrow();
        assertDecimale(new BigDecimal("860"), f2.getPesoResiduo()); // 910 - 50
        assertDecimale(new BigDecimal("140"), f2.getPesoConsumatoTotale()); // 90 + 50
        assertDecimale(new BigDecimal("14.00"), f2.getPercentualeUtilizzo());

        assertEquals(2, stampaFilamentoRepository.findByIdStampa(salvata.getId()).size());
    }

    @Test
    void rb2_consumoOltreResiduoRifiutato422() {
        // filamento "PLA Bianco" residuo 610, richiesti 700 -> violazione RB-2
        Long idFilamento = filamentoId("PLA Bianco");
        Stampa3D stampa = nuovaStampa("Stampa Troppo", EsitoStampa.FALLIMENTO);
        List<ValidationContext.FilamentoConsumo> consumi = List.of(
                new ValidationContext.FilamentoConsumo(idFilamento, new BigDecimal("700")));
        long stampePrima = stampaRepository.count();
        BigDecimal residuoPrima = filamentoRepository.findById(idFilamento).orElseThrow().getPesoResiduo();

        ValidationException ex = assertThrows(ValidationException.class,
                () -> printLabFacade.salvaStampa(stampa, consumi));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getHttpStatus());
        assertEquals("RB-2", ex.getCodiceRegola());

        // Il DB non deve essere modificato
        assertEquals(stampePrima, stampaRepository.count());
        assertDecimale(residuoPrima, filamentoRepository.findById(idFilamento).orElseThrow().getPesoResiduo());
    }

    @Test
    void rb4_ca5_11_statoIndicatoreRossoGialloVerde() {
        // ROSSO: residuo < soglia (50 < 100)
        Filamento rosso = printLabFacade.salvaFilamento(nuovoFilamento("Rosso Test", Materiale.PLA,
                new BigDecimal("1000")));
        rosso.setPesoResiduo(new BigDecimal("50"));
        assertEquals("ROSSO", rosso.getStatoIndicatore());

        // GIALLO: residuo >= soglia ma < 30% originale (200 >= 100, 200 < 300)
        Filamento giallo = printLabFacade.salvaFilamento(nuovoFilamento("Giallo Test", Materiale.PLA,
                new BigDecimal("1000")));
        giallo.setPesoResiduo(new BigDecimal("200"));
        assertEquals("GIALLO", giallo.getStatoIndicatore());

        // VERDE: residuo >= 30% originale (610 >= 300)
        Filamento verde = printLabFacade.salvaFilamento(nuovoFilamento("Verde Test", Materiale.PLA,
                new BigDecimal("1000")));
        verde.setPesoResiduo(new BigDecimal("610"));
        assertEquals("VERDE", verde.getStatoIndicatore());
    }

    // ------------------------------------------------------------
    // RF-10: filtri stampe
    // ------------------------------------------------------------

    @Test
    void rf10_filtraStampePerNomeEsitoMaterialeEDate() {
        // Nome parziale
        List<Stampa3D> perNome = printLabFacade.cercaStampe("Supporto", null, null, null, null);
        assertFalse(perNome.isEmpty());
        assertTrue(perNome.stream().allMatch(s -> s.getNome().toLowerCase().contains("supporto")));

        // Esito esatto
        List<Stampa3D> fallite = printLabFacade.cercaStampe(null, EsitoStampa.FALLIMENTO, null, null, null);
        assertFalse(fallite.isEmpty());
        assertTrue(fallite.stream().allMatch(s -> s.getEsito() == EsitoStampa.FALLIMENTO));

        // Materiale usato (PLA)
        List<Stampa3D> pla = printLabFacade.cercaStampe(null, null, "PLA", null, null);
        assertFalse(pla.isEmpty());

        // Intervallo date: tutte le stampe iniziali sono tra il 15 e il 26 marzo 2026
        List<Stampa3D> nelRange = printLabFacade.cercaStampe(null, null, null,
                LocalDateTime.of(2026, 3, 15, 0, 0),
                LocalDateTime.of(2026, 3, 26, 23, 59, 59));
        assertEquals(12, nelRange.size());
    }

    // ------------------------------------------------------------
    // RB-5: consumo cumulativo per materiale
    // ------------------------------------------------------------

    @Test
    void rb5_consumoPerMaterialeCoerente() {
        List<ConsumoMaterialeDto> result = printLabFacade.ottieniConsumoMateriale();
        assertFalse(result.isEmpty());

        for (ConsumoMaterialeDto dto : result) {
            assertTrue(dto.getConsumoTotale().compareTo(BigDecimal.ZERO) >= 0);
            assertTrue(dto.getPesoTotaleOriginale().compareTo(BigDecimal.ZERO) > 0);
            // residuoTotale = pesoTotaleOriginale - consumoTotale
            assertDecimale(dto.getPesoTotaleOriginale().subtract(dto.getConsumoTotale()),
                    dto.getResiduoTotale());
        }

        // Ogni materiale atteso deve essere presente
        List<String> materiali = result.stream().map(ConsumoMaterialeDto::getMateriale).toList();
        assertTrue(materiali.contains("PLA"));
        assertTrue(materiali.contains("PETG"));
        assertTrue(materiali.contains("ABS"));
        assertTrue(materiali.contains("TPU"));
    }

    // ------------------------------------------------------------
    // RB-6: percentuale utilizzo per bobina
    // ------------------------------------------------------------

    @Test
    void rb6_percentualeUtilizzoCalcoloCoerente() {
        // filamento "PLA Bianco": originale 1000, residuo 610, consumato 390, percentuale 39
        Long id = filamentoId("PLA Bianco");
        Map<String, Object> p = printLabFacade.ottieniPercentualeFilamento(id);

        assertEquals(id, p.get("id"));
        assertEquals("PLA Bianco", p.get("nome"));
        assertDecimale(new BigDecimal("1000"), (BigDecimal) p.get("peso_originale"));
        assertDecimale(new BigDecimal("610"), (BigDecimal) p.get("peso_residuo"));
        assertDecimale(new BigDecimal("390"), (BigDecimal) p.get("peso_consumato"));
        assertDecimale(new BigDecimal("39.00"), (BigDecimal) p.get("percentuale_utilizzo"));
        assertEquals(Boolean.TRUE, p.get("calcolo_coerente"));
    }
}
