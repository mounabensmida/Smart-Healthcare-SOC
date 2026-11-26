package tn.smarthealthcare.portail.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.portail.entities.Creneau;
import tn.smarthealthcare.portail.entities.Medecin;
import tn.smarthealthcare.portail.entities.StatutCreneau;
import tn.smarthealthcare.portail.repositories.CreneauRepository;
import tn.smarthealthcare.portail.repositories.MedecinRepository;
import tn.smarthealthcare.portail.service.RendezVousService;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Consultation des créneaux et gestion de leur disponibilité. */
@RestController
@RequestMapping("/api/creneaux")
public class CreneauController {

    @Autowired
    private CreneauRepository creneauRepository;
    @Autowired
    private MedecinRepository medecinRepository;

    // Créneaux à venir : /api/creneaux?medecinId=1&date=2026-12-01&statut=DISPONIBLE&page=0&size=10
    @GetMapping
    public Page<Creneau> creneaux(@RequestParam(required = false) Long medecinId,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                  @RequestParam(required = false) StatutCreneau statut,
                                  Pageable pageable) {
        LocalDateTime du = date != null ? date.atStartOfDay() : LocalDateTime.now();
        LocalDateTime au = date != null ? date.plusDays(1).atStartOfDay() : LocalDateTime.now().plusYears(1);
        return creneauRepository.rechercher(medecinId, statut, du, au, pageable);
    }

    // Rendre un créneau disponible ou indisponible (impossible s'il est réservé)
    @PatchMapping("/{id}")
    public Creneau changerDisponibilite(@PathVariable Long id, @RequestParam boolean disponible, Authentication auth) {
        Creneau creneau = creneauRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Créneau " + id + " introuvable"));
        Medecin medecin = medecinRepository.findById(creneau.getMedecinId()).orElseThrow();
        if (!RendezVousService.aLeRole(auth, "ADMINISTRATEUR") && !medecin.getCompte().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez gérer que vos créneaux");
        }
        if (creneau.getStatut() == StatutCreneau.RESERVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Créneau réservé : annulez d'abord le rendez-vous");
        }
        creneau.setStatut(disponible ? StatutCreneau.DISPONIBLE : StatutCreneau.INDISPONIBLE);
        return creneauRepository.save(creneau);
    }
}
