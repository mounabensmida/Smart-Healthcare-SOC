package tn.smarthealthcare.orchestrateur.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Étape ④ : publie la fiche d'urgence sur le tableau de bord. Une requête GraphQL est un simple
 * POST /graphql avec {"query": ..., "variables": ...} ; la fiche est passée en variable.
 */
@Component
public class DashboardGraphqlClient {

    private static final String MUTATION =
            "mutation($fiche: FicheUrgenceInput!) { creerFicheUrgence(fiche: $fiche) { id } }";

    private final RestClient restClient;

    public DashboardGraphqlClient(@Value("${dashboard.url}") String url) {
        this.restClient = RestClient.create(url);
    }

    /** Renvoie l'identifiant de la fiche créée. */
    public String creerFicheUrgence(Map<String, Object> fiche, String jeton) {
        JsonNode reponse = restClient.post().uri("/graphql")
                .header("Authorization", "Bearer " + jeton)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("query", MUTATION, "variables", Map.of("fiche", fiche)))
                .retrieve()
                .body(JsonNode.class);
        if (reponse.has("errors")) {   // GraphQL répond 200 même en cas d'erreur : on lit le tableau errors
            throw new IllegalStateException(reponse.get("errors").get(0).get("message").asText());
        }
        return reponse.get("data").get("creerFicheUrgence").get("id").asText();
    }
}
