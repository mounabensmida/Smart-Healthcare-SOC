package tn.smarthealthcare.orchestrateur.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Connexion du compte technique « orchestrateur » auprès d'auth-service : renvoie un jeton JWT. */
@Component
public class AuthClient {

    private final RestClient restClient;
    private final String compte;
    private final String motDePasse;

    public AuthClient(@Value("${auth.url}") String url, @Value("${orchestrateur.compte}") String compte,
                      @Value("${orchestrateur.mot-de-passe}") String motDePasse) {
        this.restClient = RestClient.create(url);
        this.compte = compte;
        this.motDePasse = motDePasse;
    }

    public String jeton() {
        JsonNode reponse = restClient.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("identifiant", compte, "motDePasse", motDePasse))
                .retrieve()
                .body(JsonNode.class);
        return reponse.get("token").asText();
    }

    public String compte() {
        return compte;
    }
}
