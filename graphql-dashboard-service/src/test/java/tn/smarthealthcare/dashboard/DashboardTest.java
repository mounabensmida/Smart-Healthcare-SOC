package tn.smarthealthcare.dashboard;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests du tableau de bord GraphQL : requêtes envoyées en POST sur /graphql (comme avec Postman).
 * Les jetons JWT sont simulés avec spring-security-test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DashboardTest {

    @Autowired
    MockMvc mockMvc;

    static RequestPostProcessor medecin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_MEDECIN"));
    }

    /** Envoie une requête GraphQL (le texte est mis dans {"query": "..."}). */
    org.springframework.test.web.servlet.ResultActions graphql(String requete, RequestPostProcessor role) throws Exception {
        String corps = "{\"query\": \"" + requete.replace("\"", "\\\"") + "\"}";
        return mockMvc.perform(post("/graphql").with(role)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    @Test
    void dossierCompletEnUneSeuleRequete() throws Exception {
        graphql("{ patient(id: \"100000000001\") { nom service constantes(dernieres: 2) { frequenceCardiaque }"
                + " alertes { type niveau } traitements { medicament } } }", medecin())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.patient.service").value("Cardiologie"))
                .andExpect(jsonPath("$.data.patient.constantes.length()").value(2))
                .andExpect(jsonPath("$.data.patient.alertes[0].type").value("CRISE_CARDIAQUE"))
                .andExpect(jsonPath("$.data.patient.traitements.length()").value(2));   // le traitement terminé n'apparaît pas
    }

    @Test
    void filtrageDynamiqueDesPatients() throws Exception {
        graphql("{ patients(service: \"Cardiologie\", niveauRisque: ELEVE) { id } }", medecin())
                .andExpect(jsonPath("$.data.patients.length()").value(2));
        graphql("{ patients { id } }", medecin())
                .andExpect(jsonPath("$.data.patients.length()").value(4));
    }

    @Test
    void historiqueDesSoinsParMorceaux() throws Exception {
        graphql("{ patient(id: \"100000000002\") { historiqueSoins(limit: 3, offset: 6) { description } } }", medecin())
                .andExpect(jsonPath("$.data.patient.historiqueSoins.length()").value(2));   // 8 soins : il en reste 2
    }

    @Test
    void mutationAjouterAlerte() throws Exception {
        graphql("mutation { ajouterAlerte(alerte: {patientId: \"100000000004\", type: CHUTE, niveau: CRITIQUE,"
                + " message: \"Chute détectée\"}) { id type niveau } }", medecin())
                .andExpect(jsonPath("$.data.ajouterAlerte.type").value("CHUTE"));
        graphql("{ patient(id: \"100000000004\") { alertes(recentes: 1) { message } } }", medecin())
                .andExpect(jsonPath("$.data.patient.alertes[0].message").value("Chute détectée"));
    }

    @Test
    void unPatientNaPasAccesAuTableauDeBord() throws Exception {
        graphql("{ patients { id } }", jwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT")))
                .andExpect(status().isForbidden());
    }
}
