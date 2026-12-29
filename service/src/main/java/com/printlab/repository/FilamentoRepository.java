package com.printlab.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.printlab.model.Filamento;
import com.printlab.model.enums.Materiale;
import com.printlab.repository.dto.ConsumoMaterialeDto;

/**
 * Repository JPA per l'entità; {@link Filamento}.
 * <p>
 * Espone il CRUD base e query custom per:
 * <ul>
 *   <li>ricerca per nome, marca, materiale (filtri schermata S3, RF-2)</li>
 *   <li>verifica esistenza nome univoco (RF-1, RF-8)</li>
 *   <li>statistiche di consumo per materiale (RB-5, query SQL nativa)</li>
 *   <li>indicatori di basso livello (RB-4)</li>
 * </ul>
 */
@Repository
public interface FilamentoRepository extends JpaRepository<Filamento, Long> {

    /**
     * Verifica se esiste una bobina con il nome indicato (esclusa un eventuale id da ignorare in modifica).
     */
    boolean existsByNome(String nome);

    /**
     * Ricerca bobine per nome contenente (case-insensitive).
     */
    List<Filamento> findByNomeContainingIgnoreCase(String nome);

    /**
     * Ricerca bobine per marca contenente (case-insensitive).
     */
    List<Filamento> findByMarcaContainingIgnoreCase(String marca);

    /**
     * Ricerca bobine per materiale esatto.
     */
    List<Filamento> findByMateriale(Materiale materiale);

    /**
     * Bobine con residuo sotto la soglia di allarme (indicatori ROSSO, RF-12/RB-4).
     */
    @Query("SELECT f FROM Filamento f WHERE f.pesoResiduo < f.sogliaAllarme")
    List<Filamento> findByPesoResiduoSottoSogliaAllarme();

    /**
     * Bobine con residuo sotto il 30% del peso originale (indicatori GIALLO, RF-13).
     */
    @Query("SELECT f FROM Filamento f WHERE f.pesoResiduo < f.pesoOriginale * 0.30")
    List<Filamento> findByPesoResiduoSottoTrentaPercento();

    /**
     * Conteo totale di bobine (endpoint /health).
     */
    @Query("SELECT COUNT(f) FROM Filamento f")
    long countFilamenti();

    /**
     * Statistiche di consumo raggruppate per materiale (RB-5).
     * Query SQL nativa: restituisce righe [materiale, consumoTotale, pesoTotaleOriginale, residuoTotale].
     * La conversione in {@link ConsumoMaterialeDto} avviene a livello di service.
     */
    @Query(value = """
        SELECT f.materiale,
               COALESCE(SUM(sf_agg.consumato), 0),
               SUM(f.peso_originale),
               SUM(f.peso_originale) - COALESCE(SUM(sf_agg.consumato), 0)
        FROM filamenti f
        LEFT JOIN (
            SELECT id_filamento, SUM(peso_consumato) AS consumato
            FROM stampe_filamento
            GROUP BY id_filamento
        ) sf_agg ON sf_agg.id_filamento = f.id
        GROUP BY f.materiale                                                                                                                                 
        ORDER BY f.materiale
    """, nativeQuery = true)
    List<Object[]> consumoPerMaterialeRaw();

    /**
     * Verifica se esistono bobine nel database (usato per distinguere DB vuoto vs popolato).
     */
    @Query("SELECT COUNT(f) FROM Filamento f")
    long countFilamentiPresenti();

    Optional<Filamento> findByNomeIgnoreCase(String nome);

    Page<Filamento> findAll(Pageable pageable);
}
