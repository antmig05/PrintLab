package com.printlab.service;

import com.printlab.model.Filamento;
import com.printlab.model.enums.Materiale;
import com.printlab.repository.FilamentoRepository;
import com.printlab.repository.StampaFilamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Service per la gestione delle bobine di filamento (Task 5.2 - Fase 5).
 * <p>
 * Espone il CRUD completo sulle bobine con le relative regole di business:
 * <ul>
 *   <li>validazione nome univoco (RF-1, RF-8)</li>
 *   <li>soglia di allarme default 100g (RB-4)</li>
 *   <li>calcolo campi derivati: peso consumato, percentuale utilizzo (RB-6)</li>
 *   <li>eliminazione bloccata se il filamento è stato usato in stampe negli ultimi 30 giorni</li>
 *   <li>inizializzazione da JSON iniziale</li>
 * </ul>
 *
 * @see FilamentoRepository
 * @see StampaFilamentoRepository
 * @see com.printlab.facade.PrintLabFacade
 */
@Service
@Transactional
public class FilamentoService {

    private static final BigDecimal SOGLIA_ALLARME_DEFAULT = new BigDecimal("100");
    private static final int GIORNI_BLOCCO_ELIMINAZIONE = 30;

    private final FilamentoRepository filamentoRepository;
    private final StampaFilamentoRepository stampaFilamentoRepository;

    public FilamentoService(FilamentoRepository filamentoRepository,
                            StampaFilamentoRepository stampaFilamentoRepository) {
        this.filamentoRepository = filamentoRepository;
        this.stampaFilamentoRepository = stampaFilamentoRepository;
    }

    // ------------------------------------------------------------------
    // Lettura
    // ------------------------------------------------------------------

    /**
     * Restituisce tutte le bobine presenti nel database.
     *
     * @return lista di filamenti (mai {@code null})
     */
    @Transactional(readOnly = true)
    public List<Filamento> trovaTutti() {
        return filamentoRepository.findAll();
    }

    /**
     * Conta il totale delle bobine presenti nel database.
     *
     * @return numero di bobine
     */
    @Transactional(readOnly = true)
    public long countFilamenti() {
        return filamentoRepository.count();
    }

    /**
     * Restituisce la bobina con l'id indicato, se presente.
     *
     * @param id id della bobina (non {@code null})
     * @return {@link Optional} contenente il filamento, vuoto se non trovato
     */
    @Transactional(readOnly = true)
    public java.util.Optional<Filamento> trovaPerId(Long id) {
        Objects.requireNonNull(id, "id non puo' essere null");
        return filamentoRepository.findById(id);
    }

    // ------------------------------------------------------------------
    // Scrittura
    // ------------------------------------------------------------------

    /**
     * Salva una nuova bobina o aggiorna una esistente.
     * <p>
     * In fase di creazione verifica che il nome non sia gi&agrave; utilizzato.
     * In fase di aggiornamento verifica che il nome non sia gi&agrave; utilizzato da
     * un'altra bobina. Imposta la soglia di allarme default (100g) se non valorizzata.
     *
     * @param filamento filamento da salvare (non {@code null})
     * @return il filamento salvato con id assegnato
     * @throws IllegalArgumentException se il nome non &egrave; univoco
     */
    public Filamento salva(Filamento filamento) {
        Objects.requireNonNull(filamento, "filamento non puo' essere null");

        validazioneNomeUnivoco(filamento);

        if (filamento.getPesoOriginale() == null
                || filamento.getPesoOriginale().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Il peso originale deve essere maggiore di 0");
        }

        if (filamento.getPesoResiduo() == null) {
            filamento.setPesoResiduo(filamento.getPesoOriginale());
        }

        if (filamento.getPesoResiduo().compareTo(BigDecimal.ZERO) < 0
                || filamento.getPesoResiduo().compareTo(filamento.getPesoOriginale()) > 0) {
            throw new IllegalArgumentException(
                    "Il peso residuo deve essere compreso tra 0 e il peso originale");
        }

        if (filamento.getSogliaAllarme() == null) {
            filamento.setSogliaAllarme(SOGLIA_ALLARME_DEFAULT);
        }

        // Inizializzazione campi derivati e timestamp prima di save() (richiesti da @NotNull)
        BigDecimal pesoConsumato = filamento.getPesoOriginale()
                .subtract(filamento.getPesoResiduo())
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        filamento.setPesoConsumatoTotale(pesoConsumato);

        BigDecimal percentuale = pesoConsumato
                .divide(filamento.getPesoOriginale(), 6, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);
        filamento.setPercentualeUtilizzo(percentuale);

        LocalDateTime now = LocalDateTime.now();
        if (filamento.getDataCreazione() == null) {
            filamento.setDataCreazione(now);
        }
        filamento.setUltimaModifica(now);

        return filamentoRepository.save(filamento);
    }

    /**
     * Aggiorna una bobina esistente.
     * <p>
     * Copia tutti i campi modificabili dal filamento fornito sull'entit&agrave;
     * recuperata dal database, poi salva applicando le stesse validazioni di
     * {@link #salva(Filamento)}.
     *
     * @param id          id della bobina da aggiornare (non {@code null})
     * @param filamento   filamento con i nuovi valori (non {@code null})
     * @return il filamento aggiornato
     * @throws IllegalArgumentException se il filamento non esiste o il nome non &egrave; univoco
     */
    public Filamento aggiorna(Long id, Filamento filamento) {
        Objects.requireNonNull(id, "id non puo' essere null");
        Objects.requireNonNull(filamento, "filamento non puo' essere null");

        Filamento esistente = filamentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Filamento id " + id + " non trovato"));

        // Copia dei campi modificabili (id non si tocca)
        esistente.setNome(filamento.getNome());
        esistente.setMarca(filamento.getMarca());
        esistente.setColore(filamento.getColore());
        esistente.setMateriale(filamento.getMateriale());
        esistente.setPesoOriginale(filamento.getPesoOriginale());
        esistente.setPesoResiduo(filamento.getPesoResiduo());
        esistente.setPesoConsumatoTotale(filamento.getPesoConsumatoTotale());
        esistente.setPercentualeUtilizzo(filamento.getPercentualeUtilizzo());
        esistente.setSogliaAllarme(filamento.getSogliaAllarme());

        return salva(esistente);
    }

    /**
     * Elimina una bobina se non risulta utilizzata in stampe degli ultimi 30 giorni.
     * <p>
     * Se il filamento ha associazioni con stampe recenti, l'eliminazione viene
     * bloccata e il metodo restituisce {@code false}.
     *
     * @param id id della bobina da eliminare (non {@code null})
     * @return {@code true} se l'eliminazione &egrave; avvenuta, {@code false} se bloccata
     * @throws IllegalArgumentException se il filamento non esiste
     */
    public boolean elimina(Long id) {
        Objects.requireNonNull(id, "id non puo' essere null");

        if (!filamentoRepository.existsById(id)) {
            throw new IllegalArgumentException("Filamento id " + id + " non trovato");
        }

        LocalDateTime dataLimite = LocalDateTime.now().minusDays(GIORNI_BLOCCO_ELIMINAZIONE);
        long associazioniRecenti = stampaFilamentoRepository.countAssociazioniRecenti(id, dataLimite);
        if (associazioniRecenti > 0) {
            return false; // bloccato: usato in stampe recenti
        }

        // Rimuove eventuali associazioni storiche (> 30 giorni) per rispettare la FK su stampe_filamento
        stampaFilamentoRepository.deleteByIdFilamento(id);
        filamentoRepository.deleteById(id);
        return true;
    }

    // ------------------------------------------------------------------
    // Inizializzazione da JSON
    // ------------------------------------------------------------------

    /**
     * Inizializza il database con una lista di filamenti letti da JSON.
     * <p>
     * Ogni mappa deve contenere le chiavi corrispondenti ai campi di
     * {@link Filamento} (usando i nomi delle colonne del database, es.
     * {@code peso_originale}, {@code peso_residuo}, ecc.).
     * Gli ID sono generati dal database ({@code IDENTITY}); restituisce la mappa
     * {@code idJson -> idGenerato} per collegare correttamente le associazioni.
     *
     * @param filamentiJson lista di mappe rappresentanti i filamenti (non {@code null})
     * @return mappa degli ID JSON agli ID assegnati dal database
     */
    public Map<Long, Long> inizializzaDaJson(List<Map<String, Object>> filamentiJson) {
        Objects.requireNonNull(filamentiJson, "filamentiJson non puo' essere null");

        Map<Long, Long> mappaId = new HashMap<>();
        for (Map<String, Object> f : filamentiJson) {
            Long jsonId = asLong(f.get("id"));
            Filamento filamento = new Filamento(
                    null,
                    asString(f.get("nome")),
                    asString(f.get("marca")),
                    asString(f.get("colore")),
                    Materiale.valueOf(asString(f.get("materiale"))),
                    asBigDecimal(f.get("peso_originale")),
                    asBigDecimal(f.get("peso_residuo")),
                    asBigDecimal(f.get("peso_consumato_totale")),
                    asBigDecimal(f.get("percentuale_utilizzo")),
                    asBigDecimal(f.get("soglia_allarme")),
                    asLocalDateTime(f.get("data_creazione")),
                    asLocalDateTime(f.get("ultima_modifica"))
            );
            Filamento salvato = filamentoRepository.save(filamento);
            if (jsonId != null) {
                mappaId.put(jsonId, salvato.getId());
            }
        }
        return mappaId;
    }

    // ------------------------------------------------------------------
    // Calcoli derivati (RB-6)
    // ------------------------------------------------------------------

    /**
     * Ricalcola la percentuale di utilizzo di una bobina.
     *
     * @param filamento filamento di cui calcolare la percentuale (non {@code null})
     * @return percentuale di utilizzo (0-100)
     */
    public BigDecimal calcolaPercentualeUtilizzo(Filamento filamento) {
        Objects.requireNonNull(filamento, "filamento non puo' essere null");

        BigDecimal pesoOriginale = filamento.getPesoOriginale();
        BigDecimal pesoConsumato = filamento.getPesoConsumatoTotale();

        if (pesoOriginale == null || pesoOriginale.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        return pesoConsumato
                .divide(pesoOriginale, 6, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Verifica se una bobina &egrave; sotto la soglia di allarme (RB-4).
     *
     * @param filamento filamento da verificare (non {@code null})
     * @return {@code true} se il residuo &egrave; inferiore alla soglia
     */
    public boolean isSottoSogliaAllarme(Filamento filamento) {
        Objects.requireNonNull(filamento, "filamento non puo' essere null");
        return filamento.isSottoSogliaAllarme();
    }

    // ------------------------------------------------------------------
    // Utilitŕ di conversione
    // ------------------------------------------------------------------

    private static Long asLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).longValue();
        return Long.valueOf(o.toString());
    }

    private static String asString(Object o) {
        if (o == null) return null;
        return o.toString();
    }

    private static BigDecimal asBigDecimal(Object o) {
        if (o == null) return null;
        return new BigDecimal(o.toString());
    }

    private static LocalDateTime asLocalDateTime(Object o) {
        if (o == null) return null;
        String s = asString(o).trim();
        return s.contains("T") ? LocalDateTime.parse(s) : LocalDate.parse(s).atStartOfDay();
    }

    private void validazioneNomeUnivoco(Filamento filamento) {
        String nome = filamento.getNome();
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Il nome della bobina è obbligatorio");
        }

        boolean esiste = filamentoRepository.existsByNome(nome);

        // Se il filamento ha già un id, esclude se stesso dal controllo (aggiornamento)
        if (esiste && filamento.getId() != null) {
            Filamento esistente = filamentoRepository.findByNomeIgnoreCase(nome).orElse(null);
            if (esistente != null && Objects.equals(esistente.getId(), filamento.getId())) {
                return; // è se stesso, va bene
            }
        }

        if (esiste) {
            throw new IllegalArgumentException(
                    "Esiste già una bobina con il nome: " + nome);
        }
    }
}
