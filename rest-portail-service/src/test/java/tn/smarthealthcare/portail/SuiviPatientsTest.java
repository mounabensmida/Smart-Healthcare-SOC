package tn.smarthealthcare.portail;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.smarthealthcare.portail.entities.Patient;
import tn.smarthealthcare.portail.entities.RendezVous;
import tn.smarthealthcare.portail.entities.StatutRendezVous;
import tn.smarthealthcare.portail.repositories.NotificationRepository;
import tn.smarthealthcare.portail.repositories.PatientRepository;
import tn.smarthealthcare.portail.repositories.RendezVousRepository;
import tn.smarthealthcare.portail.soap.DossierSoapClient;
import tn.smarthealthcare.portail.soap.VerificationAssurance;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Suivi automatique : chaque patient a ses consultations passées et une consultation à venir, sans doublon. */
@SpringBootTest
class SuiviPatientsTest {

    @Autowired SuiviPatients suivi;
    @Autowired PatientRepository patientRepository;
    @Autowired RendezVousRepository rendezVousRepository;
    @Autowired NotificationRepository notificationRepository;
    @MockitoBean DossierSoapClient dossierSoapClient;

    @Test
    void chaquePatientAUnSuiviDateParRapportAAujourdhui() {
        when(dossierSoapClient.verifierDroits(any(), any(), any()))
                .thenReturn(new VerificationAssurance("ELIGIBLE", 28, List.of()));
        suivi.entretenir();
        suivi.entretenir();   // deuxième passage : rien n'est ajouté

        Patient hedi = patientRepository.findByCompte("patient01").orElseThrow();
        List<RendezVous> liste = rendezVousRepository.rechercher(hedi.getId(), null, null,
                LocalDateTime.of(2000, 1, 1, 0, 0), LocalDateTime.of(2100, 1, 1, 0, 0), PageRequest.of(0, 50)).getContent();
        assertEquals(2, liste.stream().filter(r -> r.getStatut() == StatutRendezVous.TERMINE).count());
        List<RendezVous> aVenir = liste.stream().filter(r -> r.getDebut().isAfter(LocalDateTime.now())).toList();
        assertEquals(1, aVenir.size());
        assertEquals(StatutRendezVous.CONFIRME, aVenir.get(0).getStatut());
        assertTrue(notificationRepository.findByDestinataireOrderByDateDesc("patient01").stream()
                .anyMatch(n -> n.getMessage().startsWith("Votre consultation de suivi")));
    }
}
