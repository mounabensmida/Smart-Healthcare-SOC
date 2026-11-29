package tn.smarthealthcare.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

// AUTH_URL pointe vers un port fermé : simule le service d'authentification arrêté
// (une seule adresse IP et 15 s d'attente : sous Windows, une connexion refusée peut prendre quelques secondes)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "AUTH_URL=http://127.0.0.1:1")
@AutoConfigureWebTestClient(timeout = "15s")
class GatewayTest {

    @Autowired
    WebTestClient client;

    @Test
    void sansJetonLesRoutesProtegeesRenvoient401() {
        client.get().uri("/api/rendez-vous").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void unPatientNePeutPasAppelerLeServiceSoap() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT")))
                .post().uri("/DossierPatientWS").exchange().expectStatus().isForbidden();
    }

    @Test
    void unPatientNePeutPasAppelerLeTableauDeBordGraphQL() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT")))
                .post().uri("/graphql").exchange().expectStatus().isForbidden();
    }

    @Test
    void unPatientNePeutPasSuivreLesPrisesEnChargeNiDeclencherUneUrgence() {
        WebTestClient patient = client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT")));
        patient.get().uri("/api/prises-en-charge").exchange().expectStatus().isForbidden();
        patient.post().uri("/api/urgences/ambulances").exchange().expectStatus().isForbidden();
    }

    @Test
    void repliSoapAuFormatSoapFault() {
        client.get().uri("/fallback/soap").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody(String.class).value(corps -> assertTrue(corps.contains("<S:Fault>")));
    }

    @Test
    void repliRestAuFormatJson() {
        client.get().uri("/fallback/rest").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.status").isEqualTo(503);
    }

    @Test
    void repliAuthAuFormatJson() {
        client.get().uri("/fallback/auth").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.message")
                .isEqualTo("Le service d'authentification est momentanément indisponible");
    }

    @Test
    void repliGraphQLAuFormatErrors() {
        client.get().uri("/fallback/graphql").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.errors[0].message")
                .isEqualTo("Le tableau de bord médical est momentanément indisponible");
    }

    @Test
    void authArreteDonneLeRepli() {
        client.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"identifiant\":\"patient01\",\"motDePasse\":\"Demo2026!\"}")
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.message")
                .isEqualTo("Le service d'authentification est momentanément indisponible");
    }
}
