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

/** Tests de la fiche d'intervention d'urgence (partie A). */
@SpringBootTest
@AutoConfigureMockMvc
class FicheUrgenceTest {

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
    void lOrchestrateurCreeUneFicheEtLeMedecinLaVoit() throws Exception {
        // l'orchestrateur (compte technique ADMINISTRATEUR) crée la fiche
        graphql("mutation { creerFicheUrgence(fiche: {patientId: \"100000000003\", type: DETRESSE_RESPIRATOIRE,"
                + " niveau: CRITIQUE, message: \"Saturation O2 86 %\", droits: \"REFUSE\","
                + " motifsRefus: [\"PLAFOND_DEPASSE\"], action: AMBULANCE, reference: \"AMBULANCE-1\"}) { id action } }",
                role("ADMINISTRATEUR"))
                .andExpect(jsonPath("$.data.creerFicheUrgence.action").value("AMBULANCE"));

        // le médecin obtient en une requête le dossier du patient et sa fiche enrichie
        graphql("{ patient(id: \"100000000003\") { nom alertes(recentes: 1) { type }"
                + " fichesUrgence { droits motifsRefus reference } } }", role("MEDECIN"))
                .andExpect(jsonPath("$.data.patient.alertes[0].type").value("DETRESSE_RESPIRATOIRE"))
                .andExpect(jsonPath("$.data.patient.fichesUrgence[0].motifsRefus[0]").value("PLAFOND_DEPASSE"))
                .andExpect(jsonPath("$.data.patient.fichesUrgence[0].reference").value("AMBULANCE-1"));

        // vue du médecin de garde : dernières fiches avec le nom du patient
        graphql("{ fichesUrgence(recentes: 1) { patient { prenom } action } }", role("MEDECIN"))
                .andExpect(jsonPath("$.data.fichesUrgence[0].patient.prenom").value("Patient Trois"));
    }

    @Test
    void ficheRefuseePourUnPatientInconnu() throws Exception {
        graphql("mutation { creerFicheUrgence(fiche: {patientId: \"999\", type: CHUTE, niveau: CRITIQUE,"
                + " droits: \"ELIGIBLE\", action: AMBULANCE}) { id } }", role("ADMINISTRATEUR"))
                .andExpect(jsonPath("$.errors[0].message").exists());
    }
}
