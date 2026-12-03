package tn.smarthealthcare.dashboard.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import tn.smarthealthcare.dashboard.entities.ConstanteVitale;
import tn.smarthealthcare.dashboard.entities.Patient;
import tn.smarthealthcare.dashboard.entities.ProfilPatient;
import tn.smarthealthcare.dashboard.repositories.ConstanteVitaleRepository;
import tn.smarthealthcare.dashboard.repositories.PatientRepository;
import tn.smarthealthcare.dashboard.repositories.ProfilPatientRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Résolveurs de la surveillance en temps réel, déclarés dans surveillance.graphqls.
 * Nouveau contrôleur : DashboardController et schema.graphqls ne sont pas modifiés.
 */
@Controller
public class SurveillanceController {

    private final PatientRepository patientRepository;
    private final ConstanteVitaleRepository constanteRepository;
    private final ProfilPatientRepository profilRepository;

    public SurveillanceController(PatientRepository patientRepository, ConstanteVitaleRepository constanteRepository,
                                  ProfilPatientRepository profilRepository) {
        this.patientRepository = patientRepository;
        this.constanteRepository = constanteRepository;
        this.profilRepository = profilRepository;
    }

    @QueryMapping
    public List<Surveillance> surveillance(@Argument int points) {
        List<Surveillance> resultat = new ArrayList<>();
        for (Patient patient : patientRepository.findAll()) {
            List<ConstanteVitale> recentes = new ArrayList<>(
                    constanteRepository.findByPatientIdOrderByDateDesc(patient.getId(), PageRequest.of(0, points)));
            ConstanteVitale derniere = recentes.isEmpty() ? null : recentes.get(0);
            Collections.reverse(recentes);   // de la plus ancienne à la plus récente
            resultat.add(new Surveillance(patient, derniere,
                    recentes.stream().map(ConstanteVitale::getFrequenceCardiaque).toList(),
                    recentes.stream().map(ConstanteVitale::getSaturationO2).toList()));
        }
        return resultat;
    }

    @SchemaMapping(typeName = "Patient")
    public ProfilPatient profil(Patient patient) {
        return profilRepository.findById(patient.getId()).orElse(null);
    }

    @SchemaMapping(typeName = "Profil")
    public int age(ProfilPatient profil) {
        return Period.between(profil.getDateNaissance(), LocalDate.now()).getYears();
    }

    /** Lot de mesures envoyé par l'orchestrateur (compte technique ADMINISTRATEUR). */
    @MutationMapping
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public int enregistrerConstantes(@Argument List<ConstanteInput> constantes) {
        List<ConstanteVitale> lot = constantes.stream()
                .filter(c -> patientRepository.existsById(c.patientId()))   // capteur d'un patient inconnu : ignoré
                .map(c -> new ConstanteVitale(null, c.patientId(), c.frequenceCardiaque(), c.saturationO2(),
                        c.temperature(), c.date() == null ? LocalDateTime.now() : LocalDateTime.parse(c.date())))
                .toList();
        constanteRepository.saveAll(lot);
        return lot.size();
    }

    /** Toutes les 10 minutes : on ne garde que les 6 dernières heures de mesures (la base ne grossit pas). */
    @Scheduled(fixedDelay = 600000, initialDelay = 60000)
    @Transactional
    public void purger() {
        constanteRepository.deleteByDateBefore(LocalDateTime.now().minusHours(6));
    }
}
