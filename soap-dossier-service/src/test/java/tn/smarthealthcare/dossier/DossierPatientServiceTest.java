package tn.smarthealthcare.dossier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.smarthealthcare.dossier.dto.ComparaisonGaranties;
import tn.smarthealthcare.dossier.dto.ResultatVerification;
import tn.smarthealthcare.dossier.entities.*;
import tn.smarthealthcare.dossier.repositories.*;
import tn.smarthealthcare.dossier.ws.DossierException;
import tn.smarthealthcare.dossier.ws.DossierPatientService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests du web service avec les données fictives créées au démarrage (DossierApplication). */
@SpringBootTest
class DossierPatientServiceTest {

    @Autowired AssureRepository assureRepository;
    @Autowired GarantieRepository garantieRepository;
    @Autowired ActeMedicalRepository acteRepository;
    @Autowired FeuilleSoinsRepository feuilleRepository;
    @Autowired OperationRepository operationRepository;

    DossierPatientService service;

    @BeforeEach
    void init() {
        service = new DossierPatientService(assureRepository, garantieRepository, acteRepository,
                feuilleRepository, operationRepository);
    }

    @Test
    void patientAvecDroitsOuvertsEstEligible() {
        ResultatVerification r = service.verifierDroitsCNAM("100000000001", "12345678/42", LettreCle.CS, 1);
        assertTrue(r.isEligible());
        assertEquals(50, r.getMontantActe());
        assertEquals(40, r.getMontantRembourse());   // 80 % de 50 DT
    }

    @Test
    void chaqueMotifDeRefus() {
        assertEquals(List.of(MotifRefus.DROITS_EXPIRES),
                service.verifierDroitsCNAM("100000000002", "23456789/17", LettreCle.C, 1).getMotifs());
        assertEquals(List.of(MotifRefus.PLAFOND_DEPASSE),
                service.verifierDroitsCNAM("100000000003", "34567890/05", LettreCle.C, 1).getMotifs());
        assertEquals(List.of(MotifRefus.PATIENT_NON_ELIGIBLE),
                service.verifierDroitsCNAM("100000000004", "45678901/33", LettreCle.C, 1).getMotifs());
        assertEquals(List.of(MotifRefus.PRESTATION_NON_COUVERTE),
                service.verifierDroitsCNAM("100000000001", "12345678/42", LettreCle.AMK, 10).getMotifs());
        assertEquals(List.of(MotifRefus.INFORMATIONS_INVALIDES),
                service.verifierDroitsCNAM("100000000001", "00000000/00", LettreCle.C, 1).getMotifs());
        assertFalse(service.verifierDroitsCNAM("999999999999", "00000000/00", LettreCle.C, 1).isEligible());
    }

    @Test
    void acteFeuilleEtStatuts() throws Exception {
        ActeMedical acte = service.enregistrerActeMedical("100000000001", "PR-1", LettreCle.K, 20);
        assertEquals(50, acte.getMontant());   // K = 2.5 x 20

        FeuilleSoins feuille = service.emettreFeuilleDeSoins("100000000001", List.of(acte.getReference()), false);
        assertEquals(StatutFeuille.EMISE, feuille.getStatut());
        assertEquals(40, feuille.getMontantRembourse());
        assertEquals(64, feuille.getEmpreinte().length());   // certification SHA-256

        // un acte ne peut pas être facturé deux fois
        assertThrows(DossierException.class,
                () -> service.emettreFeuilleDeSoins("100000000001", List.of(acte.getReference()), false));
        // transitions : EMISE -> BROUILLON interdite, rejet sans motif interdit
        assertThrows(DossierException.class, () -> service.changerStatutFeuille(feuille.getNumero(), StatutFeuille.BROUILLON, null));
        assertThrows(DossierException.class, () -> service.changerStatutFeuille(feuille.getNumero(), StatutFeuille.REJETEE, ""));
        assertEquals(StatutFeuille.VALIDEE, service.changerStatutFeuille(feuille.getNumero(), StatutFeuille.VALIDEE, null).getStatut());

        assertTrue(service.consulterHistoriqueMedical("100000000001").getFeuilles().stream()
                .anyMatch(f -> f.getNumero().equals(feuille.getNumero())));
    }

    @Test
    void patientInconnu() {
        assertThrows(DossierException.class, () -> service.enregistrerActeMedical("999999999999", "PR-1", LettreCle.C, 1));
        assertThrows(DossierException.class, () -> service.consulterActesPatient("999999999999"));
    }

    @Test
    void comparaisonDesGaranties() throws Exception {
        ComparaisonGaranties c = service.comparerGaranties("100000000001", LettreCle.CS, 1, "CNAM-PRIVEE", "MUTUELLE");
        assertEquals(40, c.getGarantieA().getMontantRembourse());
        assertEquals(45, c.getGarantieB().getMontantRembourse());
        assertEquals("MUTUELLE", c.getRecommandation());
    }

    @Test
    void chaqueOperationEstTracee() {
        long avant = operationRepository.count();
        service.verifierDroitsCNAM("100000000001", "12345678/42", LettreCle.C, 1);
        assertEquals(avant + 1, operationRepository.count());
    }

    @Test
    void leWsdlEstPublie() throws Exception {
        HttpResponse<String> wsdl = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:18081/DossierPatientWS?wsdl")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, wsdl.statusCode());
        assertTrue(wsdl.body().contains("verifierDroitsCNAM"));
        assertTrue(wsdl.body().contains("emettreFeuilleDeSoins"));
    }
}
