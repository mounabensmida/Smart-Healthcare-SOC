package tn.smarthealthcare.portail.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.portail.entities.*;
import tn.smarthealthcare.portail.repositories.*;
import tn.smarthealthcare.portail.soap.DossierSoapClient;
import tn.smarthealthcare.portail.soap.VerificationAssurance;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Gestion des rendez-vous. Scénario SOAP + REST lors d'une réservation :
 * 1. le patient choisit un créneau ; 2. le portail vérifie ses droits via le service SOAP (verifierDroitsCNAM) ;
 * 3. refus -> 422 avec les motifs ; éligible -> CONFIRME ; SOAP indisponible -> EN_ATTENTE (revérifié plus tard).
 */
@Service
public class RendezVousService {

    @Autowired
    private RendezVousRepository rendezVousRepository;
    @Autowired
    private CreneauRepository creneauRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private HistoriqueRendezVousRepository historiqueRepository;
    @Autowired
    private DossierSoapClient dossierSoapClient;
    @Autowired
    private NotificationService notificationService;

    public RendezVous reserver(Authentication auth, Long creneauId, String motif) {
        Patient patient = patientDuCompte(auth);
        Creneau creneau = creneauDisponible(creneauId);
        Medecin medecin = medecinRepository.findById(creneau.getMedecinId()).orElseThrow();

        VerificationAssurance verification = verifierAssurance(patient, medecin, auth.getName());
        reserverCreneau(creneau);

        RendezVous rdv = new RendezVous(null, patient.getId(), medecin.getId(), creneau.getId(), creneau.getDebut(),
                motif, null, null, 0, LocalDateTime.now());
        appliquerVerification(rdv, verification);
        rdv = rendezVousRepository.save(rdv);

        historique(rdv, auth.getName(), "Création (" + rdv.getStatut() + ", assurance " + rdv.getStatutAssurance() + ")");
        notificationService.envoyer(patient.getCompte(), "Votre rendez-vous du " + rdv.getDebut() + " avec "
                + medecin.getNom() + (rdv.getStatut() == StatutRendezVous.CONFIRME
                ? " est confirmé." : " est enregistré, en attente de vérification de votre assurance."));
        return rdv;
    }

    public RendezVous modifier(Authentication auth, Long id, Long nouveauCreneauId, String motif) {
        RendezVous rdv = consulter(auth, id);
        if (rdv.getStatut() != StatutRendezVous.EN_ATTENTE && rdv.getStatut() != StatutRendezVous.CONFIRME) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Rendez-vous " + rdv.getStatut() + " : modification impossible");
        }
        if (nouveauCreneauId != null && !nouveauCreneauId.equals(rdv.getCreneauId())) {
            Creneau nouveau = creneauDisponible(nouveauCreneauId);
            if (!nouveau.getMedecinId().equals(rdv.getMedecinId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nouveau créneau doit être chez le même médecin");
            }
            Patient patient = patientRepository.findById(rdv.getPatientId()).orElseThrow();
            Medecin medecin = medecinRepository.findById(rdv.getMedecinId()).orElseThrow();
            VerificationAssurance verification = verifierAssurance(patient, medecin, auth.getName());
            reserverCreneau(nouveau);
            libererCreneau(rdv.getCreneauId());
            historique(rdv, auth.getName(), "Créneau modifié : " + rdv.getDebut() + " -> " + nouveau.getDebut());
            rdv.setCreneauId(nouveau.getId());
            rdv.setDebut(nouveau.getDebut());
            appliquerVerification(rdv, verification);
            notificationService.envoyer(patient.getCompte(), "Votre rendez-vous a été déplacé au " + nouveau.getDebut() + ".");
        }
        if (motif != null) {
            rdv.setMotif(motif);
            historique(rdv, auth.getName(), "Motif modifié");
        }
        return rendezVousRepository.save(rdv);
    }

    public RendezVous annuler(Authentication auth, Long id) {
        RendezVous rdv = consulter(auth, id);
        changerStatut(rdv, StatutRendezVous.ANNULE, auth.getName());
        libererCreneau(rdv.getCreneauId());
        notifierPatient(rdv, "Votre rendez-vous du " + rdv.getDebut() + " est annulé.");
        return rendezVousRepository.save(rdv);
    }

    /** Confirmation ou clôture par le médecin concerné (ou un administrateur). */
    public RendezVous changerStatut(Authentication auth, Long id, StatutRendezVous statut) {
        RendezVous rdv = consulter(auth, id);
        if (!aLeRole(auth, "ADMINISTRATEUR") && !aLeRole(auth, "MEDECIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Réservé au médecin ou à l'administrateur");
        }
        if (statut == StatutRendezVous.ANNULE) {
            return annuler(auth, id);
        }
        changerStatut(rdv, statut, auth.getName());
        if (statut == StatutRendezVous.CONFIRME) {
            notifierPatient(rdv, "Votre rendez-vous du " + rdv.getDebut() + " est confirmé.");
        }
        return rendezVousRepository.save(rdv);
    }

    /** Un patient ne voit que ses rendez-vous, un médecin que les siens, l'administrateur tous. */
    public RendezVous consulter(Authentication auth, Long id) {
        RendezVous rdv = rendezVousRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous " + id + " introuvable"));
        boolean autorise = aLeRole(auth, "ADMINISTRATEUR")
                || (aLeRole(auth, "PATIENT") && rdv.getPatientId().equals(patientDuCompte(auth).getId()))
                || (aLeRole(auth, "MEDECIN") && rdv.getMedecinId().equals(medecinDuCompte(auth).getId()));
        if (!autorise) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé à ce rendez-vous");
        }
        return rdv;
    }

    /** Recherche par date, médecin et statut, avec pagination. */
    public Page<RendezVous> rechercher(Authentication auth, LocalDate date, Long medecinId, StatutRendezVous statut,
                                       Pageable pageable) {
        Long patientId = null;
        if (aLeRole(auth, "PATIENT")) {
            patientId = patientDuCompte(auth).getId();
        } else if (aLeRole(auth, "MEDECIN")) {
            medecinId = medecinDuCompte(auth).getId();
        }
        LocalDateTime du = date != null ? date.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0);
        LocalDateTime au = date != null ? date.plusDays(1).atStartOfDay() : LocalDateTime.of(2100, 1, 1, 0, 0);
        return rendezVousRepository.rechercher(patientId, medecinId, statut, du, au, pageable);
    }

    /** Toutes les 2 minutes : nouvelle vérification d'assurance des rendez-vous EN_ATTENTE. */
    @Scheduled(fixedDelay = 120000, initialDelay = 60000)
    public void reverifierRendezVousEnAttente() {
        for (RendezVous rdv : rendezVousRepository.findByStatutAndStatutAssurance(StatutRendezVous.EN_ATTENTE, "EN_ATTENTE")) {
            Patient patient = patientRepository.findById(rdv.getPatientId()).orElseThrow();
            Medecin medecin = medecinRepository.findById(rdv.getMedecinId()).orElseThrow();
            VerificationAssurance verification = dossierSoapClient.verifierDroits(patient, medecin, "systeme");
            if (verification.statut().equals("ELIGIBLE")) {
                appliquerVerification(rdv, verification);
                historique(rdv, "systeme", "Assurance vérifiée : rendez-vous confirmé");
                notifierPatient(rdv, "Votre rendez-vous du " + rdv.getDebut() + " est confirmé.");
            } else if (verification.statut().equals("REFUSE")) {
                rdv.setStatutAssurance("REFUSE");
                changerStatut(rdv, StatutRendezVous.ANNULE, "systeme");
                libererCreneau(rdv.getCreneauId());
                notifierPatient(rdv, "Votre rendez-vous du " + rdv.getDebut() + " est annulé : prise en charge refusée "
                        + verification.motifs());
            }
            rendezVousRepository.save(rdv);
        }
    }

    // ------------------------------------------------------------------ méthodes internes

    private VerificationAssurance verifierAssurance(Patient patient, Medecin medecin, String utilisateur) {
        VerificationAssurance verification = dossierSoapClient.verifierDroits(patient, medecin, utilisateur);
        if (verification.statut().equals("REFUSE")) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Prise en charge refusée : " + verification.motifs());
        }
        return verification;
    }

    private void appliquerVerification(RendezVous rdv, VerificationAssurance verification) {
        rdv.setStatutAssurance(verification.statut());
        rdv.setMontantRembourse(verification.montantRembourse());
        rdv.setStatut(verification.statut().equals("ELIGIBLE") ? StatutRendezVous.CONFIRME : StatutRendezVous.EN_ATTENTE);
    }

    private Creneau creneauDisponible(Long creneauId) {
        Creneau creneau = creneauRepository.findById(creneauId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Créneau " + creneauId + " introuvable"));
        if (creneau.getStatut() != StatutCreneau.DISPONIBLE || creneau.getDebut().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Créneau " + creneauId + " non disponible");
        }
        return creneau;
    }

    /** Le verrou optimiste (@Version) fait échouer la deuxième réservation simultanée du même créneau. */
    private void reserverCreneau(Creneau creneau) {
        creneau.setStatut(StatutCreneau.RESERVE);
        try {
            creneauRepository.saveAndFlush(creneau);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Créneau " + creneau.getId() + " déjà réservé");
        }
    }

    private void libererCreneau(Long creneauId) {
        creneauRepository.findById(creneauId).ifPresent(c -> {
            c.setStatut(StatutCreneau.DISPONIBLE);
            creneauRepository.save(c);
        });
    }

    private void changerStatut(RendezVous rdv, StatutRendezVous nouveau, String auteur) {
        if (!rdv.getStatut().peutPasserA(nouveau)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transition interdite : " + rdv.getStatut() + " -> " + nouveau);
        }
        historique(rdv, auteur, "Statut : " + rdv.getStatut() + " -> " + nouveau);
        rdv.setStatut(nouveau);
    }

    private void historique(RendezVous rdv, String auteur, String action) {
        historiqueRepository.save(new HistoriqueRendezVous(null, rdv.getId(), LocalDateTime.now(), auteur, action));
    }

    private void notifierPatient(RendezVous rdv, String message) {
        patientRepository.findById(rdv.getPatientId()).ifPresent(p -> notificationService.envoyer(p.getCompte(), message));
    }

    private Patient patientDuCompte(Authentication auth) {
        return patientRepository.findByCompte(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Aucun profil patient pour " + auth.getName()));
    }

    private Medecin medecinDuCompte(Authentication auth) {
        return medecinRepository.findByCompte(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Aucun profil médecin pour " + auth.getName()));
    }

    public static boolean aLeRole(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}
