package tn.smarthealthcare.portail.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.portail.entities.*;
import tn.smarthealthcare.portail.repositories.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Urgences déclenchées par l'orchestrateur (partie A) : envoi d'une ambulance ou réservation
 * du premier créneau libre pour un patient. La vérification d'assurance (SOAP) est déjà faite
 * par l'orchestrateur : son résultat est seulement enregistré dans le rendez-vous.
 * Nouvelle classe : aucune classe existante du portail n'est modifiée (Open/Closed).
 */
@Service
public class UrgenceService {

    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private CreneauRepository creneauRepository;
    @Autowired
    private RendezVousRepository rendezVousRepository;
    @Autowired
    private HistoriqueRendezVousRepository historiqueRepository;
    @Autowired
    private DemandeAmbulanceRepository demandeAmbulanceRepository;
    @Autowired
    private NotificationService notificationService;

    public DemandeAmbulance envoyerAmbulance(String identifiantPatient, String motif, String demandeur) {
        Patient patient = patient(identifiantPatient);
        DemandeAmbulance demande = demandeAmbulanceRepository.save(new DemandeAmbulance(null, patient.getId(),
                identifiantPatient, patient.getAdresse(), motif, "ENVOYEE", demandeur, LocalDateTime.now()));
        notificationService.envoyer(patient.getCompte(), "Une ambulance a été envoyée à votre domicile.");
        return demande;
    }

    public RendezVous reserverRendezVousUrgence(String identifiantPatient, String motif, String statutAssurance,
                                                double montantRembourse, String demandeur) {
        Patient patient = patient(identifiantPatient);
        LocalDateTime maintenant = LocalDateTime.now();
        Creneau creneau = creneauRepository.rechercher(null, StatutCreneau.DISPONIBLE, maintenant,
                        maintenant.plusDays(30), PageRequest.of(0, 1))
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Aucun créneau disponible"));

        creneau.setStatut(StatutCreneau.RESERVE);
        try {
            creneauRepository.saveAndFlush(creneau);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Créneau " + creneau.getId() + " déjà réservé");
        }

        RendezVous rdv = rendezVousRepository.save(new RendezVous(null, patient.getId(), creneau.getMedecinId(),
                creneau.getId(), creneau.getDebut(), "URGENCE : " + motif, StatutRendezVous.CONFIRME,
                statutAssurance, montantRembourse, maintenant));
        historiqueRepository.save(new HistoriqueRendezVous(null, rdv.getId(), maintenant, demandeur,
                "Création en urgence (assurance " + statutAssurance + ")"));
        notificationService.envoyer(patient.getCompte(), "Un rendez-vous d'urgence vous a été réservé le "
                + rdv.getDebut().format(DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH'h'mm", Locale.FRENCH)) + ".");
        return rdv;
    }

    // Recherche par identifiant patient (IUP) : peu de patients, la liste complète suffit
    private Patient patient(String identifiantPatient) {
        return patientRepository.findAll().stream()
                .filter(p -> identifiantPatient.equals(p.getIdentifiantPatient()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient inconnu : " + identifiantPatient));
    }
}
