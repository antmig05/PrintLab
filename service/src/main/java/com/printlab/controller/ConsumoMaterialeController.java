package com.printlab.controller;

import com.printlab.facade.PrintLabFacade;
import com.printlab.repository.dto.ConsumoMaterialeDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controller per il consumo cumulativo di filamento per materiale (Task 7.5 - Fase 7).
 * <p>
 * Espone {@code GET /consumo-materiale} che restituisce il consumo cumulativo
 * raggruppato per tipo di materiale (RB-5), utilizzando una query SQL di aggregazione
 * equivalente a:
 * <pre>
 * SELECT f.materiale,
 *        SUM(sf.peso_consumato) as consumo_totale,
 *        SUM(f.peso_originale) as peso_totale_originale,
 *        SUM(f.peso_originale) - SUM(sf.peso_consumato) as residuo_totale
 * FROM filamenti f
 * LEFT JOIN stampe_filamento sf ON sf.id_filamento = f.id
 * GROUP BY f.materiale
 * </pre>
 * <p>
 * Delega la logica a {@link PrintLabFacade#ottieniConsumoMateriale()}.
 *
 * @see PrintLabFacade#ottieniConsumoMateriale()
 */
@RestController
@RequestMapping("/consumo-materiale")
public class ConsumoMaterialeController {

    private final PrintLabFacade facade;

    public ConsumoMaterialeController(PrintLabFacade facade) {
        this.facade = facade;
    }

    /**
     * Restituisce il consumo cumulativo di filamento raggruppato per materiale.
     *
     * @return lista di {@link ConsumoMaterialeDto}, uno per materiale, codice {@code 200 OK}
     */
    @GetMapping
    public List<ConsumoMaterialeDto> getConsumoMateriale() {
        return facade.ottieniConsumoMateriale();
    }
}
