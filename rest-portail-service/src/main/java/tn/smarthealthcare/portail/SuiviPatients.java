package tn.smarthealthcare.portail;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.portail.entities.*;
import tn.smarthealthcare.portail.repositories.*;
import tn.smarthealthcare.portail.service.NotificationService;
import tn.smarthealthcare.portail.soap.DossierSoapClient;
import tn.smarthealthcare.portail.soap.VerificationAssurance;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Suivi régulier des patients de démonstration (données FICTIVES), tenu à jour automatiquement :
 * - à la première visite : deux consultations passées avec le médecin traitant (rendez-vous TERMINE) ;
 * - chaque jour : si le patient n'a plus de rendez-vous à venir, sa prochaine consultation de suivi est
 *   réservée chez son médecin traitant (premier créneau libre), après vérification de ses droits par SOAP,
 *   et le patient reçoit une notification.
 * Ainsi le patient, son médecin et l'administrateur voient les mêmes rendez-vous, datés par rapport au jour actuel.
 */
@Component
@ConditionalOnProperty(name = "suivi.actif", havingValue = "true", matchIfMissing = true)
public class SuiviPatients {

    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH'h'mm", Locale.FRENCH);

    private final PatientRepository patientRepository;
    private final MedecinRepository medecinRepository;
    private final CreneauRepository creneauRepository;
    private final RendezVousRepository rendezVousRepository;
    private final HistoriqueRendezVousRepository historiqueRepository;
    private final DossierSoapClient dossierSoapClient;
    private final NotificationService notificationService;

    public SuiviPatients(PatientRepository patientRepository, MedecinRepository medecinRepository,
                         CreneauRepository creneauRepository, RendezVousRepository rendezVousRepository,
                         HistoriqueRendezVousRepository historiqueRepository, DossierSoapClient dossierSoapClient,
                         NotificationService notificationService) {
        this.patientRepository = patientRepository;
        this.medecinRepository = medecinRepository;
        this.creneauRepository = creneauRepository;
        this.rendezVousRepository = rendezVousRepository;
        this.historiqueRepository = historiqueRepository;
        this.dossierSoapClient = dossierSoapClient;
        this.notificationService = notificationService;
    }

    /** Au démarrage (après 30 s, le temps que le service SOAP réponde) puis toutes les 10 minutes. */
    @Scheduled(initialDelay = 30000, fixedDelay = 600000)
    public void entretenir() {
        for (String[] p : DonneesDemo.PATIENTS) {
            Patient patient = patientRepository.findByCompte(p[0]).orElse(null);
            Medecin medecin = medecinRepository.findByCompte(p[8]).orElse(null);
            if (patient == null || medecin == null) continue;
            if (aucunRendezVous(patient)) {
                consultationsPassees(patient, medecin);
            }
            if (!rendezVousAVenir(patient)) {
                prochaineConsultation(patient, medecin);
            }
        }
    }

    private boolean aucunRendezVous(Patient patient) {
        return rendezVousRepository.rechercher(patient.getId(), null, null, LocalDateTime.of(2000, 1, 1, 0, 0),
                LocalDateTime.of(2100, 1, 1, 0, 0), PageRequest.of(0, 1)).isEmpty();
    }

    private boolean rendezVousAVenir(Patient patient) {
        LocalDateTime maintenant = LocalDateTime.now();
        return rendezVousRepository.rechercher(patient.getId(), null, null, maintenant, maintenant.plusYears(1),
                        PageRequest.of(0, 20))
                .stream().anyMatch(r -> r.getStatut() == StatutRendezVous.CONFIRME || r.getStatut() == StatutRendezVous.EN_ATTENTE);
    }

    /** Deux consultations de suivi déjà faites, il y a environ 1 et 3 mois (comme l'historique des soins). */
    private void consultationsPassees(Patient patient, Medecin medecin) {
        LocalDate aujourdhui = LocalDate.now();
        for (int mois : new int[]{3, 1}) {
            LocalDateTime debut = aujourdhui.minusMonths(mois).minusDays(patient.getId() % 5).atTime(10, 0);
            RendezVous rdv = rendezVousRepository.save(new RendezVous(null, patient.getId(), medecin.getId(), null, debut,
                    "Consultation de suivi", StatutRendezVous.TERMINE, "ELIGIBLE", 0, debut.minusDays(10)));
            historiqueRepository.save(new HistoriqueRendezVous(null, rdv.getId(), debut, "systeme", "Consultation effectuée"));
        }
    }

    /** Premier créneau libre du médecin traitant (à partir de demain), si l'assurance couvre la consultation. */
    private void prochaineConsultation(Patient patient, Medecin medecin) {
        LocalDateTime demain = LocalDate.now().plusDays(1).atStartOfDay();
        Creneau creneau = creneauRepository.rechercher(medecin.getId(), StatutCreneau.DISPONIBLE, demain,
                demain.plusDays(14), PageRequest.of((int) (patient.getId() % 3), 1)).stream().findFirst().orElse(null);
        if (creneau == null) return;

        VerificationAssurance verification = dossierSoapClient.verifierDroits(patient, medecin, "systeme");
        if (!verification.statut().equals("ELIGIBLE")) return;   // refus ou SOAP indisponible : nouvel essai plus tard

        creneau.setStatut(StatutCreneau.RESERVE);
        creneauRepository.saveAndFlush(creneau);
        RendezVous rdv = rendezVousRepository.save(new RendezVous(null, patient.getId(), medecin.getId(), creneau.getId(),
                creneau.getDebut(), "Consultation de suivi", StatutRendezVous.CONFIRME, verification.statut(),
                verification.montantRembourse(), LocalDateTime.now()));
        historiqueRepository.save(new HistoriqueRendezVous(null, rdv.getId(), LocalDateTime.now(), "systeme",
                "Consultation de suivi programmée (assurance ELIGIBLE)"));
        notificationService.envoyer(patient.getCompte(), "Votre consultation de suivi avec " + medecin.getNom()
                + " est programmée le " + rdv.getDebut().format(FORMAT) + ".");
    }
}
