package com.printlab.llm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Objects;

/**
 * DTO di output strutturato della diagnosi LLM.
 * <p>
 * Coerente con il Criterio di Accettazione 5.3 di SPEC.md:
 * <pre>{ "problema": "...", "gravita": "...", "cause_possible": [...],
 * "soluzione": "...", "azioni_consigliate": [...], "parametri_raccomandati": {...} }</pre>
 *
 * @see com.printlab.llm.DiagnosisValidator
 */
public class DiagnosisResponse {

    /** Problema riscontrato (es. Warping, Stringing, ...). */
    private String problema;

    /** Gravità del problema (es. Bassa, Media, Alta, Critica). */
    private String gravita;

    /** Cause possibili del problema. */
    @SerializedName("cause_possibili")
    @JsonProperty("cause_possibili")
    private List<String> causePossibili;

    /** Soluzione consigliata. */
    private String soluzione;

    /** Azioni consigliate per risolvere/mitigare il problema. */
    @SerializedName("azioni_consigliate")
    @JsonProperty("azioni_consigliate")
    private List<String> azioniConsigliati;

    /** Parametri di stampa raccomandati (temperatura ugello, piatto, ecc.). */
    @SerializedName("parametri_raccomandati")
    @JsonProperty("parametri_raccomandati")
    private ParametriRaccomandati parametriRaccomandati;

    public DiagnosisResponse() {
    }

    public DiagnosisResponse(String problema, String gravita, List<String> causePossibili,
                             String soluzione, List<String> azioniConsigliati,
                             ParametriRaccomandati parametriRaccomandati) {
        this.problema = problema;
        this.gravita = gravita;
        this.causePossibili = causePossibili;
        this.soluzione = soluzione;
        this.azioniConsigliati = azioniConsigliati;
        this.parametriRaccomandati = parametriRaccomandati;
    }

    public String getProblema() {
        return problema;
    }

    public void setProblema(String problema) {
        this.problema = problema;
    }

    public String getGravita() {
        return gravita;
    }

    public void setGravita(String gravita) {
        this.gravita = gravita;
    }

    public List<String> getCausePossibili() {
        return causePossibili;
    }

    public void setCausePossibili(List<String> causePossibili) {
        this.causePossibili = causePossibili;
    }

    public String getSoluzione() {
        return soluzione;
    }

    public void setSoluzione(String soluzione) {
        this.soluzione = soluzione;
    }

    public List<String> getAzioniConsigliati() {
        return azioniConsigliati;
    }

    public void setAzioniConsigliati(List<String> azioniConsigliati) {
        this.azioniConsigliati = azioniConsigliati;
    }

    public ParametriRaccomandati getParametriRaccomandati() {
        return parametriRaccomandati;
    }

    public void setParametriRaccomandati(ParametriRaccomandati parametriRaccomandati) {
        this.parametriRaccomandati = parametriRaccomandati;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        DiagnosisResponse that = (DiagnosisResponse) o;
        return Objects.equals(problema, that.problema)
                && Objects.equals(gravita, that.gravita)
                && Objects.equals(causePossibili, that.causePossibili)
                && Objects.equals(soluzione, that.soluzione)
                && Objects.equals(azioniConsigliati, that.azioniConsigliati)
                && Objects.equals(parametriRaccomandati, that.parametriRaccomandati);
    }

    @Override
    public int hashCode() {
        return Objects.hash(problema, gravita, causePossibili, soluzione, azioniConsigliati,
                parametriRaccomandati);
    }

    @Override
    public String toString() {
        return "DiagnosisResponse{"
                + "problema='" + problema + '\''
                + ", gravita='" + gravita + '\''
                + ", causePossibili=" + causePossibili
                + ", soluzione='" + soluzione + '\''
                + ", azioniConsigliati=" + azioniConsigliati
                + ", parametriRaccomandati=" + parametriRaccomandati
                + '}';
    }

    /**
     * Parametri di stampa raccomandati per risolvere il problema diagnosticato.
     * Valori fisici coerenti con il materiale usato (es. temperatura ugello/piatto per PLA vs ABS).
     */
    public static class ParametriRaccomandati {

        @SerializedName("temperatura_ugello")
        @JsonProperty("temperatura_ugello")
        private String temperaturaUgello;
        @SerializedName("temperatura_piatto")
        @JsonProperty("temperatura_piatto")
        private String temperaturaPiatto;
        @SerializedName("velocita_stampa")
        @JsonProperty("velocita_stampa")
        private String velocitaStampa;
        @SerializedName("raffreddamento")
        @JsonProperty("raffreddamento")
        private String raffreddamento;
        @SerializedName("adesione_piatto")
        @JsonProperty("adesione_piatto")
        private String adesionePiatto;

        public ParametriRaccomandati() {
        }

        public ParametriRaccomandati(String temperaturaUgello, String temperaturaPiatto,
                                     String velocitaStampa, String raffreddamento,
                                     String adesionePiatto) {
            this.temperaturaUgello = temperaturaUgello;
            this.temperaturaPiatto = temperaturaPiatto;
            this.velocitaStampa = velocitaStampa;
            this.raffreddamento = raffreddamento;
            this.adesionePiatto = adesionePiatto;
        }

        public String getTemperaturaUgello() {
            return temperaturaUgello;
        }

        public void setTemperaturaUgello(String temperaturaUgello) {
            this.temperaturaUgello = temperaturaUgello;
        }

        public String getTemperaturaPiatto() {
            return temperaturaPiatto;
        }

        public void setTemperaturaPiatto(String temperaturaPiatto) {
            this.temperaturaPiatto = temperaturaPiatto;
        }

        public String getVelocitaStampa() {
            return velocitaStampa;
        }

        public void setVelocitaStampa(String velocitaStampa) {
            this.velocitaStampa = velocitaStampa;
        }

        public String getRaffreddamento() {
            return raffreddamento;
        }

        public void setRaffreddamento(String raffreddamento) {
            this.raffreddamento = raffreddamento;
        }

        public String getAdesionePiatto() {
            return adesionePiatto;
        }

        public void setAdesionePiatto(String adesionePiatto) {
            this.adesionePiatto = adesionePiatto;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            ParametriRaccomandati that = (ParametriRaccomandati) o;
            return Objects.equals(temperaturaUgello, that.temperaturaUgello)
                    && Objects.equals(temperaturaPiatto, that.temperaturaPiatto)
                    && Objects.equals(velocitaStampa, that.velocitaStampa)
                    && Objects.equals(raffreddamento, that.raffreddamento)
                    && Objects.equals(adesionePiatto, that.adesionePiatto);
        }

        @Override
        public int hashCode() {
            return Objects.hash(temperaturaUgello, temperaturaPiatto, velocitaStampa,
                    raffreddamento, adesionePiatto);
        }

        @Override
        public String toString() {
            return "ParametriRaccomandati{"
                    + "temperaturaUgello='" + temperaturaUgello + '\''
                    + ", temperaturaPiatto='" + temperaturaPiatto + '\''
                    + ", velocitaStampa='" + velocitaStampa + '\''
                    + ", raffreddamento='" + raffreddamento + '\''
                    + ", adesionePiatto='" + adesionePiatto + '\''
                    + '}';
        }
    }
}
