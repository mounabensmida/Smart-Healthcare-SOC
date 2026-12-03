package tn.smarthealthcare.dashboard.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import tn.smarthealthcare.dashboard.entities.Alerte;
import tn.smarthealthcare.dashboard.entities.FicheUrgence;
import tn.smarthealthcare.dashboard.entities.Patient;
import tn.smarthealthcare.dashboard.repositories.AlerteRepository;
import tn.smarthealthcare.dashboard.repositories.FicheUrgenceRepository;
import tn.smarthealthcare.dashboard.repositories.PatientRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Résolveurs de la fiche d'urgence (partie A), déclarés dans urgence.graphqls.
 * Nouveau contrôleur : DashboardController et schema.graphqls ne sont pas modifiés.
 */
@Controller
public class FicheUrgenceController {

    private final FicheUrgenceRepository ficheRepository;
    private final PatientRepository patientRepository;
    private final AlerteRepository alerteRepository;

    public FicheUrgenceController(FicheUrgenceRepository ficheRepository, PatientRepository patientRepository,
                                  AlerteRepository alerteRepository) {
        this.ficheRepository = ficheRepository;
        this.patientRepository = patientRepository;
        this.alerteRepository = alerteRepository;
    }

    @QueryMapping
    public List<FicheUrgence> fichesUrgence(@Argument int recentes) {
        return ficheRepository.findAllByOrderByDateDesc(PageRequest.of(0, recentes));
    }

    @SchemaMapping(typeName = "Patient")
    public List<FicheUrgence> fichesUrgence(Patient patient) {
        return ficheRepository.findByPatientIdOrderByDateDesc(patient.getId());
    }

    @SchemaMapping(typeName = "FicheUrgence")
    public Patient patient(FicheUrgence fiche) {
        return patientRepository.findById(fiche.getPatientId()).orElse(null);
    }

    @MutationMapping
    public FicheUrgence creerFicheUrgence(@Argument FicheUrgenceInput fiche) {
        if (!patientRepository.existsById(fiche.patientId())) {
            throw new IllegalArgumentException("Patient inconnu : " + fiche.patientId());
        }
        // heure de l'alerte si elle est fournie (journée de démonstration rejouée), sinon maintenant
        LocalDateTime maintenant = fiche.date() == null ? LocalDateTime.now() : LocalDateTime.parse(fiche.date());
        // l'alerte rejoint aussi l'historique du patient (champ Patient.alertes)
        alerteRepository.save(new Alerte(null, fiche.patientId(), fiche.type(), fiche.niveau(), fiche.message(), maintenant));
        return ficheRepository.save(new FicheUrgence(null, fiche.patientId(), fiche.type(), fiche.niveau(),
                fiche.message(), fiche.droits(),
                fiche.motifsRefus() == null ? List.of() : fiche.motifsRefus(),
                fiche.montantRembourse() == null ? 0 : fiche.montantRembourse(),
                fiche.action(), fiche.reference(), maintenant));
    }
}
