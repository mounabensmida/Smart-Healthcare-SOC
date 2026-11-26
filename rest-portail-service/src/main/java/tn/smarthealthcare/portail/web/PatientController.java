package tn.smarthealthcare.portail.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.portail.entities.Ordonnance;
import tn.smarthealthcare.portail.entities.Patient;
import tn.smarthealthcare.portail.repositories.OrdonnanceRepository;
import tn.smarthealthcare.portail.repositories.PatientRepository;

/** Profil du patient connecté et historique de ses ordonnances. */
@RestController
@RequestMapping("/api/patients")
public class PatientController {

    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private OrdonnanceRepository ordonnanceRepository;

    // Liste des patients (administrateur)
    @GetMapping
    public Page<Patient> patients(Pageable pageable) {
        return patientRepository.findAll(pageable);
    }

    @GetMapping("/me")
    public Patient monProfil(Authentication auth) {
        return patientDuCompte(auth);
    }

    // Mise à jour complète du profil (l'identifiant patient et le matricule ne sont pas modifiables)
    @PutMapping("/me")
    public Patient modifierProfil(@Valid @RequestBody Patient modifie, Authentication auth) {
        Patient patient = patientDuCompte(auth);
        patient.setNom(modifie.getNom());
        patient.setPrenom(modifie.getPrenom());
        patient.setEmail(modifie.getEmail());
        patient.setTelephone(modifie.getTelephone());
        patient.setAdresse(modifie.getAdresse());
        return patientRepository.save(patient);
    }

    // Mise à jour partielle des coordonnées : seuls les champs envoyés sont modifiés
    @PatchMapping("/me/coordonnees")
    public Patient modifierCoordonnees(@RequestBody Patient coordonnees, Authentication auth) {
        Patient patient = patientDuCompte(auth);
        if (coordonnees.getEmail() != null) patient.setEmail(coordonnees.getEmail());
        if (coordonnees.getTelephone() != null) patient.setTelephone(coordonnees.getTelephone());
        if (coordonnees.getAdresse() != null) patient.setAdresse(coordonnees.getAdresse());
        return patientRepository.save(patient);
    }

    // Historique des prescriptions et ordonnances du patient connecté
    @GetMapping("/me/ordonnances")
    public Page<Ordonnance> mesOrdonnances(Pageable pageable, Authentication auth) {
        return ordonnanceRepository.findByPatientIdOrderByDateDesc(patientDuCompte(auth).getId(), pageable);
    }

    private Patient patientDuCompte(Authentication auth) {
        return patientRepository.findByCompte(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil patient introuvable"));
    }
}
