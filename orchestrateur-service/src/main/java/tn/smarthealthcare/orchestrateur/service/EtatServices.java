package tn.smarthealthcare.orchestrateur.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.orchestrateur.client.TelemetrieClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * État des services appelés par l'orchestrateur : un service est « en ligne » s'il répond
 * (quel que soit le code HTTP) en moins d'une seconde.
 */
@Component
public class EtatServices {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
    private final TelemetrieClient telemetrieClient;
    private final Map<String, String> adresses = new LinkedHashMap<>();

    public EtatServices(TelemetrieClient telemetrieClient,
                        @Value("${auth.url}") String auth, @Value("${dossier.soap.url}") String soap,
                        @Value("${portail.url}") String portail, @Value("${dashboard.url}") String dashboard) {
        this.telemetrieClient = telemetrieClient;
        adresses.put("auth", auth + "/api/auth/jwks");
        adresses.put("soap", soap + "?wsdl");
        adresses.put("rest", portail + "/api/medecins");
        adresses.put("graphql", dashboard + "/graphiql");
    }

    public Map<String, Boolean> verifier() {
        Map<String, Boolean> etat = new LinkedHashMap<>();
        etat.put("grpc", telemetrieClient.connecte());
        adresses.forEach((nom, url) -> etat.put(nom, repond(url)));
        etat.put("orchestrateur", true);
        return etat;
    }

    private boolean repond(String url) {
        try {
            HttpRequest requete = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(1)).GET().build();
            http.send(requete, HttpResponse.BodyHandlers.discarding());
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
