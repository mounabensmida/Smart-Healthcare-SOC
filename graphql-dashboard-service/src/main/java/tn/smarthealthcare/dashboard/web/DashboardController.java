package tn.smarthealthcare.dashboard.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import tn.smarthealthcare.dashboard.entities.*;
import tn.smarthealthcare.dashboard.repositories.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrôleur GraphQL (comme BookController du TP) : chaque méthode est un résolveur.
 * Les champs imbriqués d'un Patient (@SchemaMapping) ne sont calculés que si le client les demande.
 */
@Controller
public class DashboardController {

    private final PatientRepository patientRepository;
    private final ConstanteVitaleRepository constanteRepository;
    private final AlerteRepository alerteRepository;
    private final TraitementRepository traitementRepository;
    private final SoinRepository soinRepository;

    public DashboardController(PatientRepository patientRepository, ConstanteVitaleRepository constanteRepository,
                               AlerteRepository alerteRepository, TraitementRepository traitementRepository,
                               SoinRepository soinRepository) {
        this.patientRepository = patientRepository;
        this.constanteRepository = constanteRepository;
        this.alerteRepository = alerteRepository;
        this.traitementRepository = traitementRepository;
        this.soinRepository = soinRepository;
    }

    // ------------------------------------------------------------------ requêtes

    @QueryMapping
    public Patient patient(@Argument String id) {
        return patientRepository.findById(id).orElse(null);
    }

    @QueryMapping
    public List<Patient> patients(@Argument String service, @Argument String pathologie,
                                  @Argument NiveauRisque niveauRisque) {
        return patientRepository.rechercher(service, pathologie, niveauRisque);
    }

    // ------------------------------------------------------------------ champs d'un patient

    @SchemaMapping
    public List<ConstanteVitale> constantes(Patient patient, @Argument int dernieres) {
        return constanteRepository.findByPatientIdOrderByDateDesc(patient.getId(), PageRequest.of(0, dernieres));
    }

    @SchemaMapping
    public List<Alerte> alertes(Patient patient, @Argument int recentes) {
        return alerteRepository.findByPatientIdOrderByDateDesc(patient.getId(), PageRequest.of(0, recentes));
    }

    @SchemaMapping
    public List<Traitement> traitements(Patient patient) {
        return traitementRepository.findByPatientIdAndEnCoursTrue(patient.getId());
    }

    @SchemaMapping
    public List<Soin> historiqueSoins(Patient patient, @Argument int limit, @Argument int offset) {
        return soinRepository.findByPatientIdOrderByDateDesc(patient.getId()).stream()
                .skip(offset)
                .limit(limit)
                .toList();
    }

    // ------------------------------------------------------------------ mutation

    @MutationMapping
    public Alerte ajouterAlerte(@Argument AlerteInput alerte) {
        if (!patientRepository.existsById(alerte.patientId())) {
            throw new IllegalArgumentException("Patient inconnu : " + alerte.patientId());
        }
        Alerte nouvelle = new Alerte(null, alerte.patientId(), alerte.type(), alerte.niveau(),
                alerte.message(), LocalDateTime.now());
        return alerteRepository.save(nouvelle);
    }
}
