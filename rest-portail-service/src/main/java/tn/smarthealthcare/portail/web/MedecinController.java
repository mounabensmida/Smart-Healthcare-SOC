package tn.smarthealthcare.portail.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.portail.entities.Disponibilite;
import tn.smarthealthcare.portail.entities.Medecin;
import tn.smarthealthcare.portail.repositories.DisponibiliteRepository;
import tn.smarthealthcare.portail.repositories.MedecinRepository;
import tn.smarthealthcare.portail.service.PlanningService;
import tn.smarthealthcare.portail.service.RendezVousService;

import java.util.List;
import java.util.Map;

/** Médecins et gestion de leurs disponibilités. */
@RestController
@RequestMapping("/api/medecins")
public class MedecinController {

    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private DisponibiliteRepository disponibiliteRepository;
    @Autowired
    private PlanningService planningService;

    @GetMapping
    public List<Medecin> medecins() {
        return medecinRepository.findAll();
    }

    @GetMapping("/{id}/disponibilites")
    public List<Disponibilite> disponibilites(@PathVariable Long id) {
        return disponibiliteRepository.findByMedecinId(id);
    }

    // Ajouter un horaire de disponibilité (le médecin lui-même ou un administrateur)
    @PostMapping("/{id}/disponibilites")
    @ResponseStatus(HttpStatus.CREATED)
    public Disponibilite ajouterDisponibilite(@PathVariable Long id, @Valid @RequestBody Disponibilite dispo,
                                              Authentication auth) {
        verifierPlanningGerable(id, auth);
        if (!dispo.getHeureFin().isAfter(dispo.getHeureDebut())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'heure de fin doit être après l'heure de début");
        }
        boolean chevauche = disponibiliteRepository.findByMedecinId(id).stream().anyMatch(d -> d.getJour() == dispo.getJour()
                && d.getHeureDebut().isBefore(dispo.getHeureFin()) && dispo.getHeureDebut().isBefore(d.getHeureFin()));
        if (chevauche) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet horaire chevauche une disponibilité existante");
        }
        dispo.setId(null);
        dispo.setMedecinId(id);
        return disponibiliteRepository.save(dispo);
    }

    @DeleteMapping("/{id}/disponibilites/{dispoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerDisponibilite(@PathVariable Long id, @PathVariable Long dispoId, Authentication auth) {
        verifierPlanningGerable(id, auth);
        disponibiliteRepository.deleteById(dispoId);
    }

    // Générer les créneaux des prochains jours à partir des disponibilités
    @PostMapping("/{id}/creneaux")
    public Map<String, Integer> genererCreneaux(@PathVariable Long id, @RequestParam(defaultValue = "14") int jours,
                                                Authentication auth) {
        verifierPlanningGerable(id, auth);
        return Map.of("creneauxCrees", planningService.genererCreneaux(id, jours));
    }

    private void verifierPlanningGerable(Long medecinId, Authentication auth) {
        Medecin medecin = medecinRepository.findById(medecinId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Médecin " + medecinId + " introuvable"));
        if (!RendezVousService.aLeRole(auth, "ADMINISTRATEUR") && !medecin.getCompte().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez gérer que votre propre planning");
        }
    }
}
