package com.printlab.controller.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO di richiesta per l'endpoint {@code POST /stampe} (Task 7.4 - Fase 7).
 * <p>
 * Espone i campi JSON come descritti in {@code API.md}, usando {@code snake_case}
 * per i campi dei filamenti associati ({@code id_filamento}, {@code peso_consumato}).
 * <p>
 * Viene convertito in {@link com.printlab.model.Stampa3D} e in una lista di
 * {@link com.printlab.validation.context.ValidationContext.FilamentoConsumo}
 * prima di essere passato al facade.
 */
public class StampaCreazioneRequest {

    private String nome;
    private String esito;
    private String descrizione;
    private List<FilamentoConsumoRequest> filamenti;

    public StampaCreazioneRequest() {
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEsito() {
        return esito;
    }

    public void setEsito(String esito) {
        this.esito = esito;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public void setDescrizione(String descrizione) {
        this.descrizione = descrizione;
    }

    public List<FilamentoConsumoRequest> getFilamenti() {
        return filamenti;
    }

    public void setFilamenti(List<FilamentoConsumoRequest> filamenti) {
        this.filamenti = filamenti;
    }

    /**
     * DTO per il consumo di un singolo filamento associato alla stampa.
     */
    public static class FilamentoConsumoRequest {
        private Long id_filamento;
        private BigDecimal peso_consumato;

        public FilamentoConsumoRequest() {
        }

        public Long getId_filamento() {
            return id_filamento;
        }

        public void setId_filamento(Long id_filamento) {
            this.id_filamento = id_filamento;
        }

        public BigDecimal getPeso_consumato() {
            return peso_consumato;
        }

        public void setPeso_consumato(BigDecimal peso_consumato) {
            this.peso_consumato = peso_consumato;
        }
    }
}
