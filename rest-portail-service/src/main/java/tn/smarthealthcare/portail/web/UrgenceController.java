package tn.smarthealthcare.portail.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.portail.entities.DemandeAmbulance;
import tn.smarthealthcare.portail.entities.RendezVous;
import tn.smarthealthcare.portail.service.RendezVousService;
import tn.smarthealthcare.portail.service.UrgenceService;

/**
 * Urgences (partie A) : appelées par l'orchestrateur après une alerte gRPC.
 * Réservé au rôle ADMINISTRATEUR (compte technique « orchestrateur ») ; le contrôle est fait ici,
 * la configuration de sécurité existante n'est pas modifiée.
 */
@RestController
@RequestMapping("/api/urgences")
public class UrgenceController {

    @Autowired
    private UrgenceService urgenceService;

    public record AmbulanceRequest(@NotBlank String identifiantPatient, @NotBlank String motif) {
    }

    public record RendezVousUrgenceRequest(@NotBlank String identifiantPatient, @NotBlank String motif,
                                           @NotBlank String statutAssurance, double montantRembourse) {
    }

    @PostMapping("/ambulances")
    @ResponseStatus(HttpStatus.CREATED)
    public DemandeAmbulance envoyerAmbulance(@Valid @RequestBody AmbulanceRequest request, Authentication auth) {
        verifierAdministrateur(auth);
        return urgenceService.envoyerAmbulance(request.identifiantPatient(), request.motif(), auth.getName());
    }

    @PostMapping("/rendez-vous")
    @ResponseStatus(HttpStatus.CREATED)
    public RendezVous reserverRendezVous(@Valid @RequestBody RendezVousUrgenceRequest request, Authentication auth) {
        verifierAdministrateur(auth);
        return urgenceService.reserverRendezVousUrgence(request.identifiantPatient(), request.motif(),
                request.statutAssurance(), request.montantRembourse(), auth.getName());
    }

    private void verifierAdministrateur(Authentication auth) {
        if (!RendezVousService.aLeRole(auth, "ADMINISTRATEUR")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Réservé à l'orchestrateur (ADMINISTRATEUR)");
        }
    }
}
