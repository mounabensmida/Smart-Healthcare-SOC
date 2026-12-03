package tn.smarthealthcare.orchestrateur.web;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.orchestrateur.entities.PriseEnCharge;
import tn.smarthealthcare.orchestrateur.repositories.PriseEnChargeRepository;
import tn.smarthealthcare.orchestrateur.service.EtatServices;
import tn.smarthealthcare.orchestrateur.service.PriseEnChargeService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** Suivi des prises en charge déclenchées par les alertes (pour le médecin et le client Web). */
@RestController
@RequestMapping("/api/prises-en-charge")
public class PriseEnChargeController {

    private final PriseEnChargeRepository repository;
    private final PriseEnChargeService service;
    private final EtatServices etatServices;

    public PriseEnChargeController(PriseEnChargeRepository repository, PriseEnChargeService service,
                                   EtatServices etatServices) {
        this.repository = repository;
        this.service = service;
        this.etatServices = etatServices;
    }

    /** Prises en charge d'une journée : aujourd'hui par défaut, ou ?jour=2026-12-03. */
    @GetMapping
    public List<PriseEnCharge> duJour(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate jour) {
        LocalDate j = jour == null ? LocalDate.now() : jour;
        return repository.findByDateReceptionBetweenOrderByDateReceptionDesc(j.atStartOfDay(), j.plusDays(1).atStartOfDay());
    }

    /** Disponibilité des services appelés par l'orchestrateur (vue d'exploitation de l'administrateur). */
    @GetMapping("/services")
    public Map<String, Boolean> services() {
        return etatServices.verifier();
    }

    @GetMapping("/{id}")
    public PriseEnCharge une(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prise en charge introuvable"));
    }

    /** Le médecin clôture une intervention en cours. */
    @PatchMapping("/{id}/cloture")
    public PriseEnCharge cloturer(@PathVariable Long id) {
        try {
            return service.cloturer(id);
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }
}
