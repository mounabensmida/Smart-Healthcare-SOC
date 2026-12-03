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
import tn.smarthealthcare.orchestrateur.repositories.PriseEnChargeRepository;
import tn.smarthealthcare.orchestrateur.service.AlerteRecue;
import tn.smarthealthcare.orchestrateur.service.ConstantesRelais;
import tn.smarthealthcare.orchestrateur.service.EtatServices;
import tn.smarthealthcare.orchestrateur.service.JourneeDemo;
import tn.smarthealthcare.orchestrateur.service.PriseEnChargeService;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests du workflow : les 4 services appelés sont remplacés par des mocks (@MockitoBean),
 * ce qui permet aussi de simuler des pannes.
 */
@SpringBootTest(properties = "planification.active=false")   // les tâches planifiées sont appelées à la main
@AutoConfigureMockMvc
class OrchestrateurTest {

    static final AlerteRecue CRISE = new AlerteRecue("100000000001", "CRISE_CARDIAQUE", "CRITIQUE", "FC 135");
    static final AlerteRecue FIEVRE = new AlerteRecue("100000000001", "FIEVRE", "ATTENTION", "T 39.5");

    @Autowired PriseEnChargeService service;
    @Autowired PriseEnChargeRepository repository;
    @Autowired ConstantesRelais relais;
    @Autowired JourneeDemo journee;
    @Autowired MockMvc mockMvc;
    @MockitoBean TelemetrieClient telemetrieClient;   // pas de connexion gRPC pendant les tests
    @MockitoBean AuthClient authClient;
    @MockitoBean DossierSoapClient dossierSoapClient;
    @MockitoBean PortailRestClient portailRestClient;
    @MockitoBean DashboardGraphqlClient dashboardGraphqlClient;
    @MockitoBean EtatServices etatServices;

    @BeforeEach
    void init() {
        repository.deleteAll();   // chaque test part d'un historique vide
        when(authClient.jeton()).thenReturn("jeton");
        when(authClient.compte()).thenReturn("orchestrateur");
        when(portailRestClient.matricule(any(), any())).thenReturn("12345678/42");
        when(dossierSoapClient.verifierDroits(any(), any(), any(), any()))
                .thenReturn(new Droits("ELIGIBLE", 36, List.of()));
        when(portailRestClient.envoyerAmbulance(any(), any(), any())).thenReturn(7L);
        when(portailRestClient.reserverRendezVous(any(), any(), any(), anyDouble(), any())).thenReturn(12L);
        when(dashboardGraphqlClient.creerFicheUrgence(any(), any())).thenReturn("1");
        when(etatServices.verifier()).thenReturn(Map.of("auth", true, "soap", true, "rest", true, "graphql", true));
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
    void uneSeuleAmbulanceParPatientLesAlertesSuivantesSontRattachees() {
        PriseEnCharge premiere = service.traiter(CRISE);
        PriseEnCharge seconde = service.traiter(new AlerteRecue("100000000001", "CHUTE", "CRITIQUE", "Chute détectée"));
        PriseEnCharge fievre = service.traiter(FIEVRE);

        assertEquals("ENVOYEE", premiere.getStatutIntervention());
        assertEquals("RATTACHEE", seconde.getStatutIntervention());
        assertEquals(premiere.getId(), seconde.getInterventionId());
        assertEquals("AMBULANCE-7", seconde.getReference());
        assertEquals("RATTACHEE", fievre.getStatutIntervention());   // l'ambulance couvre aussi la fièvre
        verify(portailRestClient, times(1)).envoyerAmbulance(any(), any(), any());
        verify(dossierSoapClient, times(1)).verifierDroits(any(), any(), any(), any());
        verify(dashboardGraphqlClient, times(3)).creerFicheUrgence(any(), any());   // chaque alerte reste au dossier
    }

    @Test
    void apresLaClotureUneNouvelleAlerteDeclencheUneNouvelleAmbulance() {
        PriseEnCharge premiere = service.traiter(CRISE);
        service.cloturer(premiere.getId());
        PriseEnCharge nouvelle = service.traiter(CRISE);
        assertEquals("ENVOYEE", nouvelle.getStatutIntervention());
        assertNull(nouvelle.getInterventionId());
        verify(portailRestClient, times(2)).envoyerAmbulance(any(), any(), any());
    }

    @Test
    void unSeulRendezVousDUrgenceParJourEtUneCriseEnvoieQuandMemeLAmbulance() {
        service.traiter(FIEVRE);
        PriseEnCharge deuxiemeFievre = service.traiter(FIEVRE);
        PriseEnCharge crise = service.traiter(CRISE);
        assertEquals("RATTACHEE", deuxiemeFievre.getStatutIntervention());
        assertEquals("ENVOYEE", crise.getStatutIntervention());
        verify(portailRestClient, times(1)).reserverRendezVous(any(), any(), any(), anyDouble(), any());
        verify(portailRestClient, times(1)).envoyerAmbulance(any(), any(), any());
    }

    @Test
    void lAmbulanceAvanceSelonLeTempsEcoule() {
        PriseEnCharge pec = service.traiter(CRISE);
        pec.setDateReception(LocalDateTime.now().minusMinutes(5));    // partie depuis 5 min
        repository.save(pec);
        service.avancerInterventions();
        assertEquals("EN_ROUTE", repository.findById(pec.getId()).orElseThrow().getStatutIntervention());

        pec = repository.findById(pec.getId()).orElseThrow();
        pec.setDateReception(LocalDateTime.now().minusHours(1));      // depuis 1 h : intervention terminée
        repository.save(pec);
        service.avancerInterventions();
        PriseEnCharge cloturee = repository.findById(pec.getId()).orElseThrow();
        assertEquals("CLOTUREE", cloturee.getStatutIntervention());
        assertNotNull(cloturee.getDateCloture());
    }

    @Test
    void echecDeLAmbulanceLaProchaineAlerteReessaie() {
        when(portailRestClient.envoyerAmbulance(any(), any(), any()))
                .thenThrow(new ResourceAccessException("Connection refused"))
                .thenReturn(8L);
        assertEquals("ECHEC", service.traiter(CRISE).getStatutIntervention());
        PriseEnCharge seconde = service.traiter(CRISE);
        assertEquals("AMBULANCE-8", seconde.getReference());
        assertEquals("ENVOYEE", seconde.getStatutIntervention());
    }

    @Test
    void listeDuJourEtClotureParLeMedecin() throws Exception {
        PriseEnCharge pec = service.traiter(CRISE);
        PriseEnCharge ancienne = service.traiter(new AlerteRecue("100000000002", "CHUTE", "CRITIQUE", "Chute détectée"));
        ancienne.setDateReception(LocalDateTime.now().minusDays(2));
        repository.save(ancienne);

        var medecin = jwt().authorities(new SimpleGrantedAuthority("ROLE_MEDECIN"));
        mockMvc.perform(get("/api/prises-en-charge").with(medecin))
                .andExpect(jsonPath("$.length()").value(1));                     // aujourd'hui seulement
        mockMvc.perform(get("/api/prises-en-charge?jour=" + LocalDate.now().minusDays(2)).with(medecin))
                .andExpect(jsonPath("$.length()").value(1));                     // historique d'un autre jour
        mockMvc.perform(patch("/api/prises-en-charge/" + pec.getId() + "/cloture").with(medecin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statutIntervention").value("CLOTUREE"));
        mockMvc.perform(patch("/api/prises-en-charge/" + pec.getId() + "/cloture").with(medecin))
                .andExpect(status().isConflict());                               // déjà clôturée
    }

    @Test
    void lesMesuresSontEnvoyeesAuTableauDeBordParLot() {
        relais.ajouter(Telemetrie.Mesure.newBuilder().setIdentifiantPatient("100000000001").setFrequenceCardiaque(78)
                .setSaturationO2(96).setTemperature(36.8).build());
        relais.ajouter(Telemetrie.Mesure.newBuilder().setIdentifiantPatient("100000000002").setFrequenceCardiaque(84)
                .setSaturationO2(93).setTemperature(36.9).build());
        relais.envoyer();
        verify(dashboardGraphqlClient).enregistrerConstantes(argThat(lot -> lot.size() == 2
                && "100000000001".equals(lot.get(0).get("patientId"))), eq("jeton"));
    }

    @Test
    void suiviReserveAuxMedecinsEtAdministrateurs() throws Exception {
        service.traiter(CRISE);
        mockMvc.perform(get("/api/prises-en-charge").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MEDECIN"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/prises-en-charge").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void laJourneeDeDemonstrationEstRejoueeAvecLesDatesDuJour() {
        LocalDate jour = LocalDate.now();
        List<JourneeDemo.Evenement> scenario = JourneeDemo.scenario(jour);
        assertEquals(scenario, JourneeDemo.scenario(jour));                       // même jour : même scénario
        assertTrue(scenario.stream().allMatch(e -> e.heure().toLocalDate().equals(jour)));
        assertTrue(scenario.stream().anyMatch(e -> e.alerte().identifiantPatient().equals("100000000001")));   // patient01

        journee.rejouer(jour.atTime(23, 59));
        List<PriseEnCharge> liste = repository.findAll();
        assertEquals(scenario.size(), liste.size());
        assertTrue(liste.stream().allMatch(p -> p.getDateReception().toLocalDate().equals(jour)));
        assertTrue(liste.stream().anyMatch(p -> "RATTACHEE".equals(p.getStatutIntervention())));
        assertTrue(liste.stream().filter(p -> "AMBULANCE".equals(p.getAction()) && p.getInterventionId() == null)
                .allMatch(p -> "CLOTUREE".equals(p.getStatutIntervention())));         // 23 h 59 : missions terminées
        verify(dashboardGraphqlClient, atLeastOnce()).creerFicheUrgence(argThat(f -> f.get("date") != null), any());

        journee.rejouer(jour.atTime(23, 59));                                     // rien n'est créé deux fois
        assertEquals(scenario.size(), repository.count());
    }
}
