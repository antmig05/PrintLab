package com.printlab.validation;

import com.printlab.model.Filamento;
import com.printlab.model.Stampa3D;
import com.printlab.model.enums.EsitoStampa;
import com.printlab.model.enums.Materiale;
import com.printlab.model.enums.ProblemaComune;
import com.printlab.validation.chain.PrintValidationChain;
import com.printlab.validation.context.ValidationContext;
import com.printlab.validation.exception.ValidationException;
import com.printlab.validation.handler.Rb1Handler;
import com.printlab.validation.handler.Rb2Handler;
import com.printlab.validation.handler.Rb3Handler;
import com.printlab.validation.handler.Rb4Handler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test puro della catena di responsabilit&agrave; (RB-1, RB-2, RB-3, RB-4).
 * <p>
 * Nessun contesto Spring: gli handler vengono istanziati direttamente e il
 * {@link ValidationContext} viene popolato a mano.
 */
class PrintValidationChainTest {

    private static final LocalDateTime ORA = LocalDateTime.of(2026, 12, 29, 10, 0);

    private Filamento filamentoA; // id=1, peso 1000, residuo 610, soglia 100
    private Filamento filamentoB; // id=2, peso 1000, residuo 910, soglia 100

    @BeforeEach
    void setUp() {
        filamentoA = new Filamento(
                1L, "PLA Bianco", "eSun", "Bianco", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("610"),
                new BigDecimal("390"), new BigDecimal("39.00"),
                new BigDecimal("100"), ORA, ORA);
        filamentoB = new Filamento(
                2L, "PLA Nero", "eSun", "Nero", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("910"),
                new BigDecimal("90"), new BigDecimal("9.00"),
                new BigDecimal("100"), ORA, ORA);
    }

    private ValidationContext contestoVuoto() {
        Stampa3D stampa = new Stampa3D(
                null, "Stampa Test", EsitoStampa.SUCCESSO, "descrizione",
                ORA, ProblemaComune.WARPING, null, BigDecimal.ZERO);
        return new ValidationContext(stampa);
    }

    private ValidationContext contestoDueFilamenti(BigDecimal consumoA, BigDecimal consumoB) {
        ValidationContext context = contestoVuoto();
        context.associaFilamento(filamentoA);
        context.associaFilamento(filamentoB);
        context.aggiungiConsumo(1L, consumoA);
        context.aggiungiConsumo(2L, consumoB);
        return context;
    }

    // ------------------------------------------------------------
    // RB-2: consumo per bobina <= residuo disponibile (errore 422)
    // ------------------------------------------------------------

    @Test
    void rb2_consumoEntroResiduoPassa() {
        ValidationContext context = contestoDueFilamenti(new BigDecimal("100"), new BigDecimal("50"));
        assertDoesNotThrow(() -> new Rb2Handler().handle(context));
    }

    @Test
    void rb2_consumoOltreResiduoLancia422() {
        // residuo filamentoA = 610, richiesti 700
        ValidationContext context = contestoDueFilamenti(new BigDecimal("700"), new BigDecimal("50"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> new Rb2Handler().handle(context));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getHttpStatus());
        assertEquals("RB-2", ex.getCodiceRegola());
    }

    @Test
    void rb2_filamentoAssenteNelContestoLancia422() {
        ValidationContext context = contestoVuoto();
        context.aggiungiConsumo(99L, new BigDecimal("10")); // id 99 non associato al contesto
        ValidationException ex = assertThrows(ValidationException.class,
                () -> new Rb2Handler().handle(context));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getHttpStatus());
        assertEquals("RB-2", ex.getCodiceRegola());
    }

    // ------------------------------------------------------------
    // RB-3: somma consumi <= somma pesi originali bobine (errore 409)
    // ------------------------------------------------------------

    @Test
    void rb3_sommaConsumiEntroPesoOriginalePassa() {
        // consumi 100 + 50 = 150 <= pesi originali 1000 + 1000 = 2000
        ValidationContext context = contestoDueFilamenti(new BigDecimal("100"), new BigDecimal("50"));
        assertDoesNotThrow(() -> new Rb3Handler().handle(context));
    }

    @Test
    void rb3_sommaConsumiOltrePesoOriginaleLancia409() {
        // consumi 1200 + 900 = 2100 > pesi originali 2000
        ValidationContext context = contestoDueFilamenti(new BigDecimal("1200"), new BigDecimal("900"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> new Rb3Handler().handle(context));
        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
        assertEquals("RB-3", ex.getCodiceRegola());
    }

    // ------------------------------------------------------------
    // RB-1: aggiornamento peso residuo, consumato totale, percentuale
    // ------------------------------------------------------------

    @Test
    void rb1_aggiornaPesoResiduoConsumatoEPercentuale() {
        ValidationContext context = contestoDueFilamenti(new BigDecimal("100"), new BigDecimal("50"));
        new Rb1Handler().handle(context);

        assertTrue(context.isValidato());

        Filamento a = context.getFilamento(1L);
        assertEquals(new BigDecimal("510"), a.getPesoResiduo()); // 610 - 100
        assertEquals(new BigDecimal("490"), a.getPesoConsumatoTotale()); // 390 + 100
        assertEquals(new BigDecimal("49.00"), a.getPercentualeUtilizzo()); // 490/1000 * 100

        Filamento b = context.getFilamento(2L);
        assertEquals(new BigDecimal("860"), b.getPesoResiduo()); // 910 - 50
        assertEquals(new BigDecimal("140"), b.getPesoConsumatoTotale()); // 90 + 50
        assertEquals(new BigDecimal("14.00"), b.getPercentualeUtilizzo()); // 140/1000 * 100
    }

    // ------------------------------------------------------------
    // RB-4: allarme sotto soglia, mai bloccante
    // ------------------------------------------------------------

    @Test
    void rb4_registraFilamentoSottoSogliaSenzaBloccare() {
        Filamento sottoSoglia = new Filamento(
                3L, "PLA Quasi Finito", "eSun", "Bianco", Materiale.PLA,
                new BigDecimal("1000"), new BigDecimal("50"),
                new BigDecimal("950"), new BigDecimal("95.00"),
                new BigDecimal("100"), ORA, ORA);
        ValidationContext context = contestoVuoto();
        context.associaFilamento(sottoSoglia);
        context.aggiungiConsumo(3L, new BigDecimal("10"));

        assertDoesNotThrow(() -> new Rb4Handler().handle(context));
        assertTrue(context.getFilamentiSottoSoglia().contains(3L));
    }

    @Test
    void rb4_nonRegistraFilamentoSopraSoglia() {
        ValidationContext context = contestoDueFilamenti(new BigDecimal("10"), new BigDecimal("10"));
        assertDoesNotThrow(() -> new Rb4Handler().handle(context));
        assertFalse(context.getFilamentiSottoSoglia().contains(1L));
        assertFalse(context.getFilamentiSottoSoglia().contains(2L));
    }

    // ------------------------------------------------------------
    // Catena completa PrintValidationChain
    // ------------------------------------------------------------

    @Test
    void catenaCompleta_stampaMultiBobinaValidaAggiornaEntrambiERilevaAllarmeRb4() {
        // filamentoA: residuo 610 - 550 = 60 < soglia 100 -> allarme RB-4
        ValidationContext context = contestoDueFilamenti(new BigDecimal("550"), new BigDecimal("50"));
        PrintValidationChain catena = new PrintValidationChain(
                new Rb2Handler(), new Rb3Handler(), new Rb1Handler(), new Rb4Handler());
        assertDoesNotThrow(() -> catena.execute(context));

        assertTrue(context.isValidato());
        Filamento a = context.getFilamento(1L);
        assertEquals(new BigDecimal("60"), a.getPesoResiduo());
        assertTrue(context.getFilamentiSottoSoglia().contains(1L)); // allarme RB-4 rilevato
        Filamento b = context.getFilamento(2L);
        assertEquals(new BigDecimal("860"), b.getPesoResiduo());
    }

    @Test
    void catenaCompleta_rb2FallisceInterrompeCatenaSenzaMutareFilamenti() {
        // consumo 700 > residuo 610 su filamentoA: RB-2 fallisce e interrompe
        ValidationContext context = contestoDueFilamenti(new BigDecimal("700"), new BigDecimal("50"));
        BigDecimal residuoPrima = context.getFilamento(1L).getPesoResiduo();
        PrintValidationChain catena = new PrintValidationChain(
                new Rb2Handler(), new Rb3Handler(), new Rb1Handler(), new Rb4Handler());
        ValidationException ex = assertThrows(ValidationException.class, () -> catena.execute(context));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getHttpStatus());
        assertEquals("RB-2", ex.getCodiceRegola());
        assertFalse(context.isValidato());
        // RB-1 non deve aver mutato i filamenti
        assertEquals(residuoPrima, context.getFilamento(1L).getPesoResiduo());
    }

    @Test
    void catenaCompleta_tuttiHandlerPresenti() {
        PrintValidationChain catena = new PrintValidationChain(
                new Rb2Handler(), new Rb3Handler(), new Rb1Handler(), new Rb4Handler());
        assertEquals(4, catena.getChain().size());
    }
}
