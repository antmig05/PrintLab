package com.printlab.app;

import com.printlab.app.model.Filamento;
import com.printlab.app.model.Stampa3D;
import com.printlab.app.model.enums.EsitoStampa;
import com.printlab.app.model.enums.Materiale;
import com.printlab.app.model.enums.ProblemaComune;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test sui modelli client-side del modulo {@code app}: {@link Filamento},
 * {@link Stampa3D} e gli enum {@link EsitoStampa}, {@link ProblemaComune},
 * {@link Materiale}.
 * <p>
 * Test puri JUnit 5: nessun backend, nessun LLM, nessun TestFX.
 */
class FilamentoModelTest {

    /* ------------------------------------------------------------------ */
    /*  Filamento: indicatori RB-4 / RF-12 / RF-13                        */
    /* ------------------------------------------------------------------ */

    @Test
    @DisplayName("ROSSO: residuo sotto soglia di allarme (RB-4)")
    void statoIndicatoreRossoQuandoSottoSoglia() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("50"),
                new BigDecimal("950"), new BigDecimal("95"),
                new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertTrue(f.isSottoSogliaAllarme());
        assertEquals("ROSSO", f.getStatoIndicatore());
    }

    @Test
    @DisplayName("GIALLO: residuo >= soglia ma < 30% dell'originale (RF-13)")
    void statoIndicatoreGialloSottoTrentaPercento() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("200"),
                new BigDecimal("800"), new BigDecimal("80"),
                new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertFalse(f.isSottoSogliaAllarme()); // 200 >= 100
        assertTrue(f.isSottoTrentaPercento()); // 200 < 300 (30% di 1000)
        assertEquals("GIALLO", f.getStatoIndicatore());
    }

    @Test
    @DisplayName("VERDE: residuo >= 30% dell'originale")
    void statoIndicatoreVerdeSopraTrentaPercento() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("450"),
                new BigDecimal("550"), new BigDecimal("55"),
                new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertFalse(f.isSottoSogliaAllarme());
        assertFalse(f.isSottoTrentaPercento()); // 450 >= 300
        assertEquals("VERDE", f.getStatoIndicatore());
    }

    @Test
    @DisplayName("Limite: residuo uguale a soglia non scatta ROSSO (resta GIALLO)")
    void sogliaUgualeNonScattaAllarme() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("100"),
                new BigDecimal("900"), new BigDecimal("90"),
                new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertFalse(f.isSottoSogliaAllarme()); // 100 < 100 è falso
        assertTrue(f.isSottoTrentaPercento()); // 100 < 300
        assertEquals("GIALLO", f.getStatoIndicatore());
    }

    @Test
    @DisplayName("Limite: residuo uguale al 30% esatto non scatta GIALLO (è VERDE)")
    void trentaPercentoEsattoNonScattaGiallo() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("300"),
                new BigDecimal("700"), new BigDecimal("70"),
                new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertFalse(f.isSottoSogliaAllarme());
        assertFalse(f.isSottoTrentaPercento()); // 300 < 300 è falso
        assertEquals("VERDE", f.getStatoIndicatore());
    }

    @Test
    @DisplayName("Null: pesoResiduo null → mai sotto soglia, indicatore VERDE")
    void residuoNullNonScattaAllarme() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                new BigDecimal("1000"), null,
                new BigDecimal("1000"), BigDecimal.ZERO,
                new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertFalse(f.isSottoSogliaAllarme());
        assertFalse(f.isSottoTrentaPercento());
        assertEquals("VERDE", f.getStatoIndicatore());
    }

    @Test
    @DisplayName("Null: sogliaAllarme null → mai sotto sogilla")
    void sogliaNullNonScattaAllarme() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("50"),
                new BigDecimal("950"), new BigDecimal("95"),
                null,
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertFalse(f.isSottoSogliaAllarme());
        // residuo 50 < 30% di 1000 (300) → GIALLO
        assertEquals("GIALLO", f.getStatoIndicatore());
    }

    @Test
    @DisplayName("Null: pesoOriginale null → isSottoTrentaPercento falso")
    void pesoOriginaleNullNonScattaGiallo() {
        Filamento f = new Filamento(
                1L, "PLA Naturale", "Hatchbox", "Naturale", Materiale.PLA,
                null, new BigDecimal("50"),
                new BigDecimal("50"), BigDecimal.ZERO,
                new BigDecimal("100"),
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 10, 0));

        assertFalse(f.isSottoTrentaPercento());
    }

    @Test
    @DisplayName("Filamento: getter, setter e toString")
    void filamentoGetterSetterToString() {
        LocalDateTime ora = LocalDateTime.of(2026, 12, 17, 10, 30);
        Filamento f = new Filamento();
        f.setId(7L);
        f.setNome("ABS Nero");
        f.setMarca("Sunlu");
        f.setColore("Nero");
        f.setMateriale(Materiale.ABS);
        f.setPesoOriginale(new BigDecimal("1000"));
        f.setPesoResiduo(new BigDecimal("700"));
        f.setPesoConsumatoTotale(new BigDecimal("300"));
        f.setPercentualeUtilizzo(new BigDecimal("30"));
        f.setSogliaAllarme(new BigDecimal("100"));
        f.setDataCreazione(ora);
        f.setUltimaModifica(ora);

        assertEquals(7L, f.getId());
        assertEquals("ABS Nero", f.getNome());
        assertEquals("Sunlu", f.getMarca());
        assertEquals("Nero", f.getColore());
        assertEquals(Materiale.ABS, f.getMateriale());
        assertEquals(new BigDecimal("1000"), f.getPesoOriginale());
        assertEquals(new BigDecimal("700"), f.getPesoResiduo());
        assertEquals(ora, f.getDataCreazione());
        assertEquals(ora, f.getUltimaModifica());
        assertNotNull(f.toString());
        assertTrue(f.toString().contains("ABS Nero"));
    }

    @Test
    @DisplayName("Filamento: equals/hashCode basati sull'id")
    void filamentoEqualsHashCode() {
        Filamento a = new Filamento(1L, "X", null, null, null, null, null, null, null, null, null, null);
        Filamento b = new Filamento(1L, "Y", null, null, null, null, null, null, null, null, null, null);
        Filamento c = new Filamento(2L, "X", null, null, null, null, null, null, null, null, null, null);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertNotEquals(a, null);
        assertEquals(a, a);
    }

    /* ------------------------------------------------------------------ */
    /*  Stampa3D                                                          */
    /* ------------------------------------------------------------------ */

    @Test
    @DisplayName("Stampa3D: campi, getter e setter")
    void stampa3DCampi() {
        LocalDateTime ora = LocalDateTime.of(2026, 12, 17, 11, 0);
        Stampa3D s = new Stampa3D(
                3L, "Benchy", EsitoStampa.SUCCESSO, "Prova dimensionale", ora,
                ProblemaComune.WARPING, "{}", new BigDecimal("12"));

        assertEquals(3L, s.getId());
        assertEquals("Benchy", s.getNome());
        assertEquals(EsitoStampa.SUCCESSO, s.getEsito());
        assertEquals("Prova dimensionale", s.getDescrizione());
        assertEquals(ora, s.getDataCreazione());
        assertEquals(ProblemaComune.WARPING, s.getProblemaComune());
        assertEquals("{}", s.getLlmDiagnosisJson());
        assertEquals(new BigDecimal("12"), s.getConsumoTotaleFilamento());
        assertNotNull(s.toString());

        Stampa3D vuota = new Stampa3D();
        vuota.setId(9L);
        vuota.setEsito(EsitoStampa.FALLIMENTO);
        vuota.setProblemaComune(ProblemaComune.OSTRUZIONE);
        assertEquals(9L, vuota.getId());
        assertEquals(EsitoStampa.FALLIMENTO, vuota.getEsito());
        assertEquals(ProblemaComune.OSTRUZIONE, vuota.getProblemaComune());
    }

    /* ------------------------------------------------------------------ */
    /*  Enum EsitoStampa (esattamente 9 valori)                           */
    /* ------------------------------------------------------------------ */

    @Test
    @DisplayName("EsitoStampa ha esattamente 9 valori")
    void esitoStampaNoveValori() {
        assertEquals(9, EsitoStampa.values().length);
    }

    @Test
    @DisplayName("EsitoStampa daEtichetta è case-insensitive")
    void esitoStampaDaEtichettaCaseInsensitive() {
        assertEquals(EsitoStampa.WARPING, EsitoStampa.daEtichetta("warping"));
        assertEquals(EsitoStampa.WARPING, EsitoStampa.daEtichetta("WARPING"));
        assertEquals(EsitoStampa.WARPING, EsitoStampa.daEtichetta("Warping"));
        assertEquals(EsitoStampa.PICCOLE_BOLLE, EsitoStampa.daEtichetta("Piccole bolle"));
        assertEquals(EsitoStampa.PONTEGGIO_FALLITO, EsitoStampa.daEtichetta("Ponteggio fallito"));
        assertEquals(EsitoStampa.ARRICCIAMENTO_CURLING, EsitoStampa.daEtichetta("Arricciamento (Curling)"));
        assertEquals(EsitoStampa.SUCCESSO, EsitoStampa.daEtichetta("Successo"));
        assertEquals(EsitoStampa.FALLIMENTO, EsitoStampa.daEtichetta("Fallimento"));
        assertEquals(EsitoStampa.RITIRO, EsitoStampa.daEtichetta("Ritiro"));
        assertEquals(EsitoStampa.OSTRUZIONE, EsitoStampa.daEtichetta("Ostruzione"));
        assertEquals(EsitoStampa.DELAMINAZIONE, EsitoStampa.daEtichetta("Delaminazione"));
    }

    @Test
    @DisplayName("EsitoStampa daEtichetta(null) restituisce null")
    void esitoStampaDaEtichettaNull() {
        assertNull(EsitoStampa.daEtichetta(null));
    }

    @Test
    @DisplayName("EsitoStampa daEtichetta lancia eccezione su valore sconosciuto")
    void esitoStampaDaEtichettaSconosciuto() {
        assertThrows(IllegalArgumentException.class,
                () -> EsitoStampa.daEtichetta("Sconosciuto"));
        assertThrows(IllegalArgumentException.class,
                () -> EsitoStampa.daEtichetta("Warping "));
        assertThrows(IllegalArgumentException.class,
                () -> EsitoStampa.daEtichetta(""));
    }

    @Test
    @DisplayName("EsitoStampa toString restituisce l'etichetta")
    void esitoStampaToString() {
        assertEquals("Successo", EsitoStampa.SUCCESSO.toString());
        assertEquals("Ponteggio fallito", EsitoStampa.PONTEGGIO_FALLITO.toString());
    }

    /* ------------------------------------------------------------------ */
    /*  Enum ProblemaComune (esattamente 8 valori RF-14)                  */
    /* ------------------------------------------------------------------ */

    @Test
    @DisplayName("ProblemaComune ha esattamente 8 valori (RF-14)")
    void problemaComuneOttoValori() {
        assertEquals(8, ProblemaComune.values().length);
    }

    @Test
    @DisplayName("ProblemaComune daEtichetta è case-insensitive")
    void problemaComuneDaEtichetta() {
        assertEquals(ProblemaComune.WARPING, ProblemaComune.daEtichetta("warping"));
        assertEquals(ProblemaComune.WARPING, ProblemaComune.daEtichetta("WARPING"));
        assertEquals(ProblemaComune.STRINGING, ProblemaComune.daEtichetta("Stringing"));
        assertEquals(ProblemaComune.RITIRO, ProblemaComune.daEtichetta("Ritiro"));
        assertEquals(ProblemaComune.OSTRUZIONE, ProblemaComune.daEtichetta("Ostruzione"));
        assertEquals(ProblemaComune.DELAMINAZIONE, ProblemaComune.daEtichetta("Delaminazione"));
        assertEquals(ProblemaComune.PONTEGGIO_FALLITO, ProblemaComune.daEtichetta("Ponteggio fallito"));
        assertEquals(ProblemaComune.ARRICCIAMENTO_CURLING, ProblemaComune.daEtichetta("Arricciamento (Curling)"));
        assertEquals(ProblemaComune.PICCOLE_BOLLE, ProblemaComune.daEtichetta("Piccole bolle"));
    }

    @Test
    @DisplayName("ProblemaComune daEtichetta(null) restituisce null")
    void problemaComuneDaEtichettaNull() {
        assertNull(ProblemaComune.daEtichetta(null));
    }

    @Test
    @DisplayName("ProblemaComune daEtichetta lancia eccezione su valore sconosciuto")
    void problemaComuneDaEtichettaSconosciuto() {
        assertThrows(IllegalArgumentException.class,
                () -> ProblemaComune.daEtichetta("Non esiste"));
    }

    /* ------------------------------------------------------------------ */
    /*  Enum Materiale                                                    */
    /* ------------------------------------------------------------------ */

    @Test
    @DisplayName("Materiale daEtichetta accetta sia Altro che Other")
    void materialeDaEtichettaAltroEOther() {
        assertEquals(Materiale.Other, Materiale.daEtichetta("Altro"));
        assertEquals(Materiale.Other, Materiale.daEtichetta("Other"));
        assertEquals(Materiale.Other, Materiale.daEtichetta("altro"));
        assertEquals(Materiale.Other, Materiale.daEtichetta("OTHER"));
    }

    @Test
    @DisplayName("Materiale daEtichetta per i materiali standard")
    void materialeDaEtichettaStandard() {
        assertEquals(Materiale.PLA, Materiale.daEtichetta("PLA"));
        assertEquals(Materiale.PLA, Materiale.daEtichetta("pla"));
        assertEquals(Materiale.ABS, Materiale.daEtichetta("ABS"));
        assertEquals(Materiale.PETG, Materiale.daEtichetta("PETG"));
        assertEquals(Materiale.TPU, Materiale.daEtichetta("TPU"));
        assertEquals(Materiale.PVA, Materiale.daEtichetta("PVA"));
    }

    @Test
    @DisplayName("Materiale daEtichetta(null) restituisce null")
    void materialeDaEtichettaNull() {
        assertNull(Materiale.daEtichetta(null));
    }

    @Test
    @DisplayName("Materiale daEtichetta lancia eccezione su valore sconosciuto")
    void materialeDaEtichettaSconosciuto() {
        assertThrows(IllegalArgumentException.class,
                () -> Materiale.daEtichetta("Nylon"));
    }
}
