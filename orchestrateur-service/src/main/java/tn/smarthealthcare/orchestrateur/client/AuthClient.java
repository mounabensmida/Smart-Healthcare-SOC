package tn.smarthealthcare.orchestrateur.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Connexion du compte technique « orchestrateur » auprès d'auth-service : renvoie un jeton JWT.
 * Le jeton (valable 60 min) est réutilisé pendant 50 min pour ne pas se reconnecter à chaque appel.
 */
@Component
public class AuthClient {

    private final RestClient restClient;
    private final String compte;
    private final String motDePasse;
    private String jeton;
    private LocalDateTime expiration = LocalDateTime.MIN;

    public AuthClient(@Value("${auth.url}") String url, @Value("${orchestrateur.compte}") String compte,
                      @Value("${orchestrateur.mot-de-passe}") String motDePasse) {
        this.restClient = RestClient.create(url);
        this.compte = compte;
        this.motDePasse = motDePasse;
    }

    public synchronized String jeton() {
        if (jeton == null || LocalDateTime.now().isAfter(expiration)) {
            JsonNode reponse = restClient.post().uri("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("identifiant", compte, "motDePasse", motDePasse))
                    .retrieve()
                    .body(JsonNode.class);
            jeton = reponse.get("token").asText();
            expiration = LocalDateTime.now().plusMinutes(50);
        }
        return jeton;
    }

    /** Après une erreur (ex : auth-service redémarré avec une nouvelle clé), le prochain appel redemande un jeton. */
    public synchronized void oublier() {
        jeton = null;
    }

    public String compte() {
        return compte;
    }
}
