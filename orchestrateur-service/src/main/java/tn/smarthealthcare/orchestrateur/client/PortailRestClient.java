package tn.smarthealthcare.orchestrateur.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Appels au portail REST : matricule du patient (pour le SOAP) et étape ③ (ambulance ou rendez-vous). */
@Component
public class PortailRestClient {

    private final RestClient restClient;

    public PortailRestClient(@Value("${portail.url}") String url) {
        this.restClient = RestClient.create(url);
    }

    /** Matricule d'assuré du patient, lu dans la liste des patients (réservée à ADMINISTRATEUR). */
    public String matricule(String identifiantPatient, String jeton) {
        JsonNode page = restClient.get().uri("/api/patients?size=100")
                .header("Authorization", "Bearer " + jeton)
                .retrieve()
                .body(JsonNode.class);
        for (JsonNode patient : page.get("content")) {
            if (identifiantPatient.equals(patient.get("identifiantPatient").asText())) {
                return patient.get("matriculeAssure").asText();
            }
        }
        throw new IllegalStateException("Patient inconnu du portail : " + identifiantPatient);
    }

    public long envoyerAmbulance(String identifiantPatient, String motif, String jeton) {
        return post("/api/urgences/ambulances", Map.of("identifiantPatient", identifiantPatient, "motif", motif), jeton);
    }

    public long reserverRendezVous(String identifiantPatient, String motif, String statutAssurance,
                                   double montantRembourse, String jeton) {
        return post("/api/urgences/rendez-vous", Map.of("identifiantPatient", identifiantPatient, "motif", motif,
                "statutAssurance", statutAssurance, "montantRembourse", montantRembourse), jeton);
    }

    private long post(String uri, Map<String, Object> corps, String jeton) {
        JsonNode reponse = restClient.post().uri(uri)
                .header("Authorization", "Bearer " + jeton)
                .contentType(MediaType.APPLICATION_JSON)
                .body(corps)
                .retrieve()
                .body(JsonNode.class);
        return reponse.get("id").asLong();
    }
}
