package tn.smarthealthcare.portail;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.smarthealthcare.portail.entities.StatutCreneau;
import tn.smarthealthcare.portail.repositories.CreneauRepository;
import tn.smarthealthcare.portail.repositories.RendezVousRepository;
import tn.smarthealthcare.portail.soap.DossierSoapClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests des URL d'urgence appelées par l'orchestrateur (partie A). */
@SpringBootTest(properties = "suivi.actif=false")   // le suivi automatique est testé dans SuiviPatientsTest
@AutoConfigureMockMvc
class UrgenceTest {

    @Autowired MockMvc mockMvc;
    @Autowired RendezVousRepository rendezVousRepository;
    @Autowired CreneauRepository creneauRepository;
    @MockitoBean DossierSoapClient dossierSoapClient;   // pas d'appel SOAP réel pendant les tests

    @Test
    void lOrchestrateurEnvoieUneAmbulance() throws Exception {
        mockMvc.perform(post("/api/urgences/ambulances").with(compte("orchestrateur", "ADMINISTRATEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiantPatient\":\"100000000001\",\"motif\":\"CRISE_CARDIAQUE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("ENVOYEE"))
                .andExpect(jsonPath("$.demandeur").value("orchestrateur"));
    }

    @Test
    void lOrchestrateurReserveUnRendezVousDUrgence() throws Exception {
        String reponse = mockMvc.perform(post("/api/urgences/rendez-vous").with(compte("orchestrateur", "ADMINISTRATEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiantPatient\":\"100000000001\",\"motif\":\"FIEVRE\","
                                + "\"statutAssurance\":\"ELIGIBLE\",\"montantRembourse\":28}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("CONFIRME"))
                .andExpect(jsonPath("$.motif").value("URGENCE : FIEVRE"))
                .andReturn().getResponse().getContentAsString();
        Long creneauId = Long.valueOf(reponse.replaceAll(".*\"creneauId\":(\\d+).*", "$1"));
        assertEquals(StatutCreneau.RESERVE, creneauRepository.findById(creneauId).get().getStatut());
    }

    @Test
    void unPatientNePeutPasDeclencherUneUrgence() throws Exception {
        mockMvc.perform(post("/api/urgences/ambulances").with(compte("patient01", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiantPatient\":\"100000000001\",\"motif\":\"CHUTE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void patientInconnu() throws Exception {
        mockMvc.perform(post("/api/urgences/ambulances").with(compte("orchestrateur", "ADMINISTRATEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiantPatient\":\"999999999999\",\"motif\":\"CHUTE\"}"))
                .andExpect(status().isNotFound());
    }

    private RequestPostProcessor compte(String identifiant, String role) {
        return jwt().jwt(j -> j.subject(identifiant)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
