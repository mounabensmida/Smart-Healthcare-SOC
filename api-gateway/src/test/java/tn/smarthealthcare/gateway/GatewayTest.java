package tn.smarthealthcare.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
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
    void repliSoapAuFormatSoapFault() {
        client.get().uri("/fallback/soap").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody(String.class).value(corps -> corps.contains("<S:Fault>"));
    }

    @Test
    void repliRestAuFormatJson() {
        client.get().uri("/fallback/rest").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.status").isEqualTo(503);
    }
}
