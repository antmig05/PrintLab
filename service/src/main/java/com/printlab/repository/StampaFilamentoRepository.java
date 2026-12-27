package com.printlab.repository;

import com.printlab.model.StampaFilamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository JPA per l'entit&agrave; di associazione {@link StampaFilamento}.
 * <p>
 * Espone query di aggregazione usate dalle regole di business:
 * <ul>
 *   <li>RB-3: somma pesi consumati per stampa (verifica &le; peso totale bobine associate)</li>
 *   <li>RB-5 / RB-6: consumo per filamento e per stampa</li>
 * </ul>
 * e query di utilit&agrave; per verificare associazioni esistenti (constraint univoco).
 */
@Repository
public interface StampaFilamentoRepository extends JpaRepository<StampaFilamento, Long> {

    /**
     * Verifica se esiste gi&agrave; un'associazione per la coppia (stampa, filamento)
     * (constraint univoco uk_stampa_filatura).
     */
    boolean existsByIdStampaAndIdFilamento(Long idStampa, Long idFilamento);

    /**
     * Tutte le associazioni di una stampa (per calcolo consumo totale e RB-3).
     */
    @Query("SELECT sf FROM StampaFilamento sf WHERE sf.idStampa = :idStampa")
    List<StampaFilamento> findByIdStampa(@Param("idStampa") Long idStampa);

    /**
     * Tutte le associazioni di un filamento (per calcolo consumo cumulato della bobina, RB-1/RB-6).
     */
    @Query("SELECT sf FROM StampaFilamento sf WHERE sf.idFilamento = :idFilamento")
    List<StampaFilamento> findByIdFilamento(@Param("idFilamento") Long idFilamento);

    /**
     * Somma dei pesi consumati per una determinata stampa (usata in RB-3 e consumo_totale_filamento).
     */
    @Query("SELECT COALESCE(SUM(sf.pesoConsumato), 0) FROM StampaFilamento sf WHERE sf.idStampa = :idStampa")
    BigDecimal sommaPesoConsumatoPerStampa(@Param("idStampa") Long idStampa);

    /**
     * Somma dei pesi consumati per un determinato filamento (consumo cumulato bobina, RB-6).
     */
    @Query("SELECT COALESCE(SUM(sf.pesoConsumato), 0) FROM StampaFilamento sf WHERE sf.idFilamento = :idFilamento")
    BigDecimal sommaPesoConsumatoPerFilamento(@Param("idFilamento") Long idFilamento);

    /**
     * Conteo di associazioni (utile per verificare referenze prima di eliminare un filamento).
     */
    @Query("SELECT COUNT(sf) FROM StampaFilamento sf WHERE sf.idFilamento = :idFilamento")
    long countByIdFilamento(@Param("idFilamento") Long idFilamento);

    /**
     * Conta le associazioni di un filamento con stampe create negli ultimi N giorni.
     * Usato per bloccare l'eliminazione di una bobina se è stata utilizzata in stampe recenti.
     *
     * @param idFilamento id della bobina
     * @param dataLimite  data oltre cui le stampe sono considerate "recenti"
     * @return numero di associazioni recenti
     */
    @Query(value = """
        SELECT COUNT(*) FROM stampe_filamento sf
        JOIN stampe_3d s ON s.id = sf.id_stampa
        WHERE sf.id_filamento = :idFilamento
        AND s.data_creazione >= :dataLimite
    """, nativeQuery = true)
    long countAssociazioniRecenti(@Param("idFilamento") Long idFilamento,
                                  @Param("dataLimite") LocalDateTime dataLimite);

    Optional<StampaFilamento> findByIdStampaAndIdFilamento(Long idStampa, Long idFilamento);

    /**
     * Elimina tutte le associazioni storiche legate a un filamento prima
     * della cancellazione del filamento stesso (evita violazioni FK).
     */
    @Modifying
    @Query("DELETE FROM StampaFilamento sf WHERE sf.idFilamento = :idFilamento")
    void deleteByIdFilamento(@Param("idFilamento") Long idFilamento);
}
