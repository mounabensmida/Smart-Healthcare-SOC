package tn.smarthealthcare.dashboard;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** Tests de la surveillance en temps réel (surveillance.graphqls). */
@SpringBootTest
@AutoConfigureMockMvc
class SurveillanceTest {

    @Autowired
    MockMvc mockMvc;

    static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    ResultActions graphql(String requete, RequestPostProcessor role) throws Exception {
        String corps = "{\"query\": \"" + requete.replace("\"", "\\\"") + "\"}";
        return mockMvc.perform(post("/graphql").with(role).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    @Test
    void lotDeConstantesPuisVueDeSurveillance() throws Exception {
        // l'orchestrateur envoie un lot ; la mesure d'un patient inconnu est ignorée
        graphql("mutation { enregistrerConstantes(constantes: ["
                + "{patientId: \"100000000005\", frequenceCardiaque: 141, saturationO2: 95, temperature: 36.9},"
                + "{patientId: \"999\", frequenceCardiaque: 80, saturationO2: 97, temperature: 36.8}]) }", role("ADMINISTRATEUR"))
                .andExpect(jsonPath("$.data.enregistrerConstantes").value(1));

        graphql("{ surveillance(points: 5) { patient { id } derniere { frequenceCardiaque } frequences } }", role("MEDECIN"))
                .andExpect(jsonPath("$.data.surveillance.length()").value(20))
                .andExpect(jsonPath("$.data.surveillance[?(@.patient.id == '100000000005')].derniere.frequenceCardiaque").value(141))
                .andExpect(jsonPath("$.data.surveillance[0].frequences.length()").value(5));
    }

    @Test
    void unMedecinNePeutPasEcrireDesConstantes() throws Exception {
        graphql("mutation { enregistrerConstantes(constantes: [{patientId: \"100000000001\", frequenceCardiaque: 80,"
                + " saturationO2: 97, temperature: 36.8}]) }", role("MEDECIN"))
                .andExpect(jsonPath("$.errors[0].message").exists());
    }

    @Test
    void profilDuPatientAvecAge() throws Exception {
        graphql("{ patient(id: \"100000000001\") { prenom nom profil { age sexe groupeSanguin allergies ville } } }", role("MEDECIN"))
                .andExpect(jsonPath("$.data.patient.nom").value("Ben Salem"))
                .andExpect(jsonPath("$.data.patient.profil.groupeSanguin").value("A+"))
                .andExpect(jsonPath("$.data.patient.profil.allergies").value("Pénicilline"))
                .andExpect(jsonPath("$.data.patient.profil.age").isNumber());
    }
}
