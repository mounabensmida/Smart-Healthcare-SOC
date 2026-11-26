package tn.smarthealthcare.portail.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.smarthealthcare.portail.entities.HistoriqueRendezVous;
import tn.smarthealthcare.portail.entities.RendezVous;
import tn.smarthealthcare.portail.entities.StatutRendezVous;
import tn.smarthealthcare.portail.repositories.HistoriqueRendezVousRepository;
import tn.smarthealthcare.portail.service.RendezVousService;

import java.time.LocalDate;
import java.util.List;

/** Prise, consultation, modification et annulation des rendez-vous. */
@RestController
@RequestMapping("/api/rendez-vous")
public class RendezVousController {

    @Autowired
    private RendezVousService rendezVousService;
    @Autowired
    private HistoriqueRendezVousRepository historiqueRepository;

    public record ReservationRequest(@NotNull Long creneauId, String motif) {
    }

    public record ModificationRequest(Long creneauId, String motif) {
    }

    public record StatutRequest(@NotNull StatutRendezVous statut) {
    }

    // Réserver : 201 si CONFIRME, 202 si EN_ATTENTE (vérification d'assurance différée)
    @PostMapping
    public ResponseEntity<RendezVous> reserver(@Valid @RequestBody ReservationRequest request, Authentication auth) {
        RendezVous rdv = rendezVousService.reserver(auth, request.creneauId(), request.motif());
        HttpStatus statut = rdv.getStatut() == StatutRendezVous.CONFIRME ? HttpStatus.CREATED : HttpStatus.ACCEPTED;
        return ResponseEntity.status(statut).body(rdv);
    }

    // Rechercher : /api/rendez-vous?date=2026-12-01&medecinId=1&statut=CONFIRME&page=0&size=10
    @GetMapping
    public Page<RendezVous> rechercher(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                       @RequestParam(required = false) Long medecinId,
                                       @RequestParam(required = false) StatutRendezVous statut,
                                       Pageable pageable, Authentication auth) {
        return rendezVousService.rechercher(auth, date, medecinId, statut, pageable);
    }

    @GetMapping("/{id}")
    public RendezVous getOne(@PathVariable Long id, Authentication auth) {
        return rendezVousService.consulter(auth, id);
    }

    @PutMapping("/{id}")
    public RendezVous modifier(@PathVariable Long id, @RequestBody ModificationRequest request, Authentication auth) {
        return rendezVousService.modifier(auth, id, request.creneauId(), request.motif());
    }

    @PatchMapping("/{id}/statut")
    public RendezVous changerStatut(@PathVariable Long id, @Valid @RequestBody StatutRequest request, Authentication auth) {
        return rendezVousService.changerStatut(auth, id, request.statut());
    }

    // Annulation logique : le rendez-vous passe ANNULE et le créneau redevient disponible
    @DeleteMapping("/{id}")
    public RendezVous annuler(@PathVariable Long id, Authentication auth) {
        return rendezVousService.annuler(auth, id);
    }

    @GetMapping("/{id}/historique")
    public List<HistoriqueRendezVous> historique(@PathVariable Long id, Authentication auth) {
        rendezVousService.consulter(auth, id);   // contrôle d'accès
        return historiqueRepository.findByRendezVousIdOrderByDate(id);
    }
}
