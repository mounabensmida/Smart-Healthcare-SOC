package tn.smarthealthcare.portail.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.portail.entities.Medecin;
import tn.smarthealthcare.portail.entities.Notification;
import tn.smarthealthcare.portail.entities.Ordonnance;
import tn.smarthealthcare.portail.repositories.MedecinRepository;
import tn.smarthealthcare.portail.repositories.NotificationRepository;
import tn.smarthealthcare.portail.repositories.OrdonnanceRepository;
import tn.smarthealthcare.portail.repositories.PatientRepository;

import java.time.LocalDate;
import java.util.List;

/** Ordonnances (prescrites par un médecin) et notifications de l'utilisateur connecté. */
@RestController
@RequestMapping("/api")
public class OrdonnanceController {

    @Autowired
    private OrdonnanceRepository ordonnanceRepository;
    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private NotificationRepository notificationRepository;

    @PostMapping("/ordonnances")
    @ResponseStatus(HttpStatus.CREATED)
    public Ordonnance prescrire(@Valid @RequestBody Ordonnance ordonnance, Authentication auth) {
        Medecin medecin = medecinRepository.findByCompte(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Réservé aux médecins"));
        if (!patientRepository.existsById(ordonnance.getPatientId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient " + ordonnance.getPatientId() + " introuvable");
        }
        ordonnance.setId(null);
        ordonnance.setMedecinId(medecin.getId());
        ordonnance.setDate(LocalDate.now());
        return ordonnanceRepository.save(ordonnance);
    }

    @GetMapping("/notifications")
    public List<Notification> mesNotifications(Authentication auth) {
        return notificationRepository.findByDestinataireOrderByDateDesc(auth.getName());
    }
}
