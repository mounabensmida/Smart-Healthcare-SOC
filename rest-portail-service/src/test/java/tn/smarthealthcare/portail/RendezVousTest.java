package tn.smarthealthcare.portail;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.smarthealthcare.portail.entities.Creneau;
import tn.smarthealthcare.portail.entities.StatutCreneau;
import tn.smarthealthcare.portail.entities.StatutRendezVous;
import tn.smarthealthcare.portail.repositories.CreneauRepository;
import tn.smarthealthcare.portail.repositories.NotificationRepository;
import tn.smarthealthcare.portail.service.RendezVousService;
import tn.smarthealthcare.portail.soap.DossierSoapClient;
import tn.smarthealthcare.portail.soap.VerificationAssurance;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests du portail REST. Le service SOAP est remplacé par un mock (@MockitoBean) ;
 * les jetons JWT sont simulés avec spring-security-test.
 */
@SpringBootTest(properties = "suivi.actif=false")   // le suivi automatique est testé dans SuiviPatientsTest
@AutoConfigureMockMvc
class RendezVousTest {

    static final VerificationAssurance ELIGIBLE = new VerificationAssurance("ELIGIBLE", 40, List.of());

    @Autowired MockMvc mockMvc;
    @Autowired CreneauRepository creneauRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired RendezVousService rendezVousService;
    @MockitoBean DossierSoapClient dossierSoapClient;

    @BeforeEach
    void init() {
        when(dossierSoapClient.verifierDroits(any(), any(), any())).thenReturn(ELIGIBLE);
    }

    @Test
    void reservationAvecAssuranceAccordee() throws Exception {
        Long creneau = creneauLibre();
        reserver("patient01", creneau)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("CONFIRME"))
                .andExpect(jsonPath("$.montantRembourse").value(40.0));
        assertEquals(StatutCreneau.RESERVE, creneauRepository.findById(creneau).get().getStatut());
        assertFalse(notificationRepository.findByDestinataireOrderByDateDesc("patient01").isEmpty());
    }

    @Test
    void reservationRefuseeParLAssurance() throws Exception {
        when(dossierSoapClient.verifierDroits(any(), any(), any()))
                .thenReturn(new VerificationAssurance("REFUSE", 0, List.of("DROITS_EXPIRES")));
        Long creneau = creneauLibre();
        reserver("patient02", creneau).andExpect(status().isUnprocessableEntity());
        assertEquals(StatutCreneau.DISPONIBLE, creneauRepository.findById(creneau).get().getStatut());
    }

    @Test
    void serviceSoapIndisponiblePuisReverification() throws Exception {
        when(dossierSoapClient.verifierDroits(any(), any(), any()))
                .thenReturn(new VerificationAssurance("EN_ATTENTE", 0, List.of()));
        reserver("patient01", creneauLibre())
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));

        when(dossierSoapClient.verifierDroits(any(), any(), any())).thenReturn(ELIGIBLE);
        rendezVousService.reverifierRendezVousEnAttente();
        assertTrue(rendezVousService.rechercher(auth("admin01", "ADMINISTRATEUR"), null, null, StatutRendezVous.EN_ATTENTE,
                PageRequest.of(0, 10)).isEmpty());
    }

    @Test
    void creneauDejaReserve() throws Exception {
        Long creneau = creneauLibre();
        reserver("patient01", creneau).andExpect(status().isCreated());
        reserver("patient02", creneau).andExpect(status().isConflict());
    }

    @Test
    void annulationEtAccesAuRendezVous() throws Exception {
        Long creneau = creneauLibre();
        String reponse = reserver("patient01", creneau).andReturn().getResponse().getContentAsString();
        String id = reponse.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(get("/api/rendez-vous/" + id).with(patient("patient02"))).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/rendez-vous/" + id).with(patient("patient01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULE"));
        assertEquals(StatutCreneau.DISPONIBLE, creneauRepository.findById(creneau).get().getStatut());
        mockMvc.perform(delete("/api/rendez-vous/" + id).with(patient("patient01"))).andExpect(status().isConflict());
        mockMvc.perform(get("/api/rendez-vous/" + id + "/historique").with(patient("patient01")))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void securiteEtValidation() throws Exception {
        mockMvc.perform(get("/api/rendez-vous")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/patients").with(patient("patient01"))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/rendez-vous").with(patient("patient01"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.creneauId").exists());
    }

    @Test
    void deuxReservationsSimultaneesUnSeulSucces() throws Exception {
        Long creneau = creneauLibre();
        ExecutorService executeur = Executors.newFixedThreadPool(10);
        List<Future<Boolean>> resultats = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            resultats.add(executeur.submit(() -> {
                try {
                    rendezVousService.reserver(auth("patient01", "PATIENT"), creneau, null);
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }));
        }
        int succes = 0;
        for (Future<Boolean> f : resultats) {
            if (f.get()) succes++;
        }
        executeur.shutdown();
        assertEquals(1, succes);
    }

    @Test
    void transitionsDeStatut() {
        assertTrue(StatutRendezVous.EN_ATTENTE.peutPasserA(StatutRendezVous.CONFIRME));
        assertTrue(StatutRendezVous.CONFIRME.peutPasserA(StatutRendezVous.TERMINE));
        assertFalse(StatutRendezVous.ANNULE.peutPasserA(StatutRendezVous.CONFIRME));
        assertFalse(StatutRendezVous.TERMINE.peutPasserA(StatutRendezVous.ANNULE));
    }

    // ------------------------------------------------------------------ utilitaires

    private org.springframework.test.web.servlet.ResultActions reserver(String compte, Long creneau) throws Exception {
        return mockMvc.perform(post("/api/rendez-vous").with(patient(compte))
                .contentType(MediaType.APPLICATION_JSON).content("{\"creneauId\":" + creneau + "}"));
    }

    private Long creneauLibre() {
        Creneau c = creneauRepository.rechercher(null, StatutCreneau.DISPONIBLE, LocalDateTime.now(),
                LocalDateTime.now().plusYears(1), PageRequest.of(0, 1)).getContent().get(0);
        return c.getId();
    }

    private static RequestPostProcessor patient(String compte) {
        return jwt().jwt(j -> j.subject(compte)).authorities(new SimpleGrantedAuthority("ROLE_PATIENT"));
    }

    private static TestingAuthenticationToken auth(String compte, String role) {
        return new TestingAuthenticationToken(compte, null, "ROLE_" + role);
    }
}
