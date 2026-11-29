package tn.smarthealthcare.orchestrateur.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.orchestrateur.entities.PriseEnCharge;
import tn.smarthealthcare.orchestrateur.repositories.PriseEnChargeRepository;

import java.util.List;

/** Suivi des prises en charge déclenchées par les alertes (pour le médecin et le client Web). */
@RestController
@RequestMapping("/api/prises-en-charge")
public class PriseEnChargeController {

    private final PriseEnChargeRepository repository;

    public PriseEnChargeController(PriseEnChargeRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<PriseEnCharge> toutes() {
        return repository.findAllByOrderByDateReceptionDesc();
    }

    @GetMapping("/{id}")
    public PriseEnCharge une(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prise en charge introuvable"));
    }
}
