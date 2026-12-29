package com.printlab.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.printlab.model.Stampa3D;
import com.printlab.model.enums.EsitoStampa;

/**
 * Repository JPA per l'entit&agrave; {@link Stampa3D}.
 * <p>
 * Espone il CRUD base e query custom per:
 * <ul>
 *   <li>filtri di ricerca: nome, esito, materiale usato, intervallo date (RF-10)</li>
 *   <li>conteo totale stampe (endpoint /health)</li>
 *   <li>consumo totale filamento (RF-11)</li>
 * </ul>
 *
 * <p>Nota: i filtri che coinvolgono il "materiale" usano query SQL native perché il
 * materiale risiede sull'entit&agrave; {@link com.printlab.model.Filamento} raggiungibile
 * solo tramite l'associazione {@link com.printlab.model.StampaFilamento}, non mappata
 * come relazione bidiretzionale da {@link Stampa3D}.
 */
@Repository
public interface StampaRepository extends JpaRepository<Stampa3D, Long> {

    /**
     * Ricerca stampe per nome contenente (case-insensitive).
     */
    List<Stampa3D> findByNomeContainingIgnoreCase(String nome);

    /**
     * Ricerca stampe per esito esatto.
     */
    List<Stampa3D> findByEsito(EsitoStampa esito);

    /**
     * Ricerca stampe in un intervallo di date.
     */
    List<Stampa3D> findByDataCreazioneBetween(LocalDateTime dataInizio, LocalDateTime dataFine);

    /**
     * Stampe che utilizzano un determinato materiale (tramite associazione StampaFilamento -> Filamento).
     */
    @Query(value = """
        SELECT DISTINCT s.id, s.nome, s.esito, s.descrizione, s.data_creazione,
               s.problema_comune, s.llm_diagnosis_json, s.consumo_totale_filamento
        FROM stampe_3d s
        JOIN stampe_filamento sf ON sf.id_stampa = s.id
        JOIN filamenti f ON f.id = sf.id_filamento
        WHERE f.materiale = :materiale
    """, nativeQuery = true)
    List<Stampa3D> findByMateriale(@Param("materiale") String materiale);

    /**
     * Ricerca combinata con filtri opzionali (RF-10): nome, esito, materiale, intervallo date.
     * I parametri nulli vengono ignorati.
     */
    @Query(value = """
        SELECT s.id, s.nome, s.esito, s.descrizione, s.data_creazione,
               s.problema_comune, s.llm_diagnosis_json, s.consumo_totale_filamento
        FROM stampe_3d s
        WHERE (:nome IS NULL OR LOWER(s.nome) LIKE LOWER(CONCAT('%', :nome, '%')))
          AND (:esito IS NULL OR s.esito = :esito)
          AND (:materiale IS NULL OR EXISTS (
              SELECT 1
              FROM stampe_filamento sf
              JOIN filamenti f ON f.id = sf.id_filamento
              WHERE sf.id_stampa = s.id
                AND f.materiale = :materiale
          ))
          AND (:dataInizio IS NULL OR s.data_creazione >= :dataInizio)
          AND (:dataFine IS NULL OR s.data_creazione <= :dataFine)
    """, nativeQuery = true)
    List<Stampa3D> cercaStampe(
            @Param("nome") String nome,
            @Param("esito") String esito,
            @Param("materiale") String materiale,
            @Param("dataInizio") LocalDateTime dataInizio,
            @Param("dataFine") LocalDateTime dataFine
    );

    /**
     * Conteo totale di stampe (endpoint /health).
     */
    @Query("SELECT COUNT(s) FROM Stampa3D s")
    long countStampe();

    /**
     * Consumo totale di filamento su tutte le stampe (RF-11).
     */
    @Query("SELECT COALESCE(SUM(s.consumoTotaleFilamento), 0) FROM Stampa3D s")
    BigDecimal consumoTotaleFilamento();

    Optional<Stampa3D> findByNomeIgnoreCase(String nome);

    Page<Stampa3D> findAll(Pageable pageable);
}
