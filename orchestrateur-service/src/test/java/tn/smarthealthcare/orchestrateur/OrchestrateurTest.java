package tn.smarthealthcare.orchestrateur;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;
import tn.smarthealthcare.orchestrateur.client.*;
import tn.smarthealthcare.orchestrateur.entities.PriseEnCharge;
import tn.smarthealthcare.orchestrateur.service.AlerteRecue;
import tn.smarthealthcare.orchestrateur.service.PriseEnChargeService;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests du workflow : les 4 services appelés sont remplacés par des mocks (@MockitoBean),
 * ce qui permet aussi de simuler des pannes.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrchestrateurTest {

    static final AlerteRecue CRISE = new AlerteRecue("100000000001", "CRISE_CARDIAQUE", "CRITIQUE", "FC 135");
    static final AlerteRecue FIEVRE = new AlerteRecue("100000000001", "FIEVRE", "ATTENTION", "T 39.5");

    @Autowired PriseEnChargeService service;
    @Autowired MockMvc mockMvc;
    @MockitoBean TelemetrieClient telemetrieClient;   // pas de connexion gRPC pendant les tests
    @MockitoBean AuthClient authClient;
    @MockitoBean DossierSoapClient dossierSoapClient;
    @MockitoBean PortailRestClient portailRestClient;
    @MockitoBean DashboardGraphqlClient dashboardGraphqlClient;

    @BeforeEach
    void init() {
        when(authClient.jeton()).thenReturn("jeton");
        when(authClient.compte()).thenReturn("orchestrateur");
        when(portailRestClient.matricule(any(), any())).thenReturn("12345678/42");
        when(dossierSoapClient.verifierDroits(any(), any(), any(), any()))
                .thenReturn(new Droits("ELIGIBLE", 36, List.of()));
        when(portailRestClient.envoyerAmbulance(any(), any(), any())).thenReturn(7L);
        when(portailRestClient.reserverRendezVous(any(), any(), any(), anyDouble(), any())).thenReturn(12L);
        when(dashboardGraphqlClient.creerFicheUrgence(any(), any())).thenReturn("1");
    }

    @Test
    void alerteCritiqueAmbulancePuisFiche() {
        PriseEnCharge pec = service.traiter(CRISE);
        assertEquals("ELIGIBLE", pec.getDroits());
        assertEquals("AMBULANCE-7", pec.getReference());
        assertEquals("1", pec.getFicheId());
        assertEquals("TERMINEE", pec.getEtat());
        verify(dossierSoapClient).verifierDroits("100000000001", "12345678/42", "V", "orchestrateur");
        verify(dashboardGraphqlClient).creerFicheUrgence(argThat((Map<String, Object> f) ->
                "AMBULANCE".equals(f.get("action")) && "AMBULANCE-7".equals(f.get("reference"))), eq("jeton"));
    }

    @Test
    void alerteAttentionRendezVousDUrgence() {
        PriseEnCharge pec = service.traiter(FIEVRE);
        assertEquals("RDV-12", pec.getReference());
        verify(portailRestClient).reserverRendezVous("100000000001", "FIEVRE", "ELIGIBLE", 36, "jeton");
        verify(portailRestClient, never()).envoyerAmbulance(any(), any(), any());
    }

    @Test
    void droitsRefusesLAmbulancePartQuandMeme() {
        when(dossierSoapClient.verifierDroits(any(), any(), any(), any()))
                .thenReturn(new Droits("REFUSE", 0, List.of("DROITS_EXPIRES")));
        PriseEnCharge pec = service.traiter(CRISE);
        assertEquals("REFUSE", pec.getDroits());
        assertEquals("DROITS_EXPIRES", pec.getMotifsRefus());
        assertEquals("AMBULANCE-7", pec.getReference());
        assertEquals("TERMINEE", pec.getEtat());
    }

    @Test
    void soapEnPanneLeWorkflowContinue() {
        when(dossierSoapClient.verifierDroits(any(), any(), any(), any()))
                .thenThrow(new RuntimeException("SOAP indisponible"));
        PriseEnCharge pec = service.traiter(CRISE);
        assertEquals("NON_VERIFIES", pec.getDroits());
        assertEquals("AMBULANCE-7", pec.getReference());
        assertEquals("1", pec.getFicheId());
        assertEquals("PARTIELLE", pec.getEtat());
        assertTrue(pec.getErreurs().contains("Droits (SOAP)"));
    }

    @Test
    void restEnPanneLaFicheEstQuandMemePubliee() {
        when(portailRestClient.envoyerAmbulance(any(), any(), any()))
                .thenThrow(new ResourceAccessException("Connection refused"));
        PriseEnCharge pec = service.traiter(CRISE);
        assertEquals("ECHEC", pec.getReference());
        assertEquals("1", pec.getFicheId());
        assertEquals("PARTIELLE", pec.getEtat());
    }

    @Test
    void suiviReserveAuxMedecinsEtAdministrateurs() throws Exception {
        service.traiter(CRISE);
        mockMvc.perform(get("/api/prises-en-charge").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MEDECIN"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/prises-en-charge").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT"))))
                .andExpect(status().isForbidden());
    }
}
