package tn.smarthealthcare.portail;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;
import tn.smarthealthcare.portail.entities.*;
import tn.smarthealthcare.portail.repositories.*;
import tn.smarthealthcare.portail.service.PlanningService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

@SpringBootApplication
@EnableScheduling
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class PortailApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortailApplication.class, args);
    }

    /** Données fictives : les comptes correspondent à auth-service, les IUP au service SOAP. */
    @Bean
    CommandLineRunner start(PatientRepository patientRepository, MedecinRepository medecinRepository,
                            DisponibiliteRepository disponibiliteRepository, OrdonnanceRepository ordonnanceRepository,
                            PlanningService planningService) {
        return args -> {
            // Données de démonstration créées seulement si la base est vide (base persistante avec Docker)
            if (patientRepository.count() == 0) {
                patientRepository.save(new Patient(null, "patient01", "100000000001", "12345678/42", "Fictif", "Patient Un",
                        "patient01@exemple.test", "+21670000001", "Tunis"));
                patientRepository.save(new Patient(null, "patient02", "100000000002", "23456789/17", "Fictif", "Patient Deux",
                        "patient02@exemple.test", "+21670000002", "Sfax"));     // droits expirés côté SOAP
                patientRepository.save(new Patient(null, "patient03", "100000000003", "34567890/05", "Fictif", "Patient Trois",
                        "patient03@exemple.test", "+21670000003", "Sousse"));   // plafond atteint côté SOAP

                Medecin generaliste = medecinRepository.save(new Medecin(null, "medecin01", "Dr Fictif Un", "Médecine générale", "C", 1));
                Medecin cardiologue = medecinRepository.save(new Medecin(null, "medecin02", "Dr Fictif Deux", "Cardiologie", "CS", 1));

                for (DayOfWeek jour : DayOfWeek.values()) {
                    if (jour != DayOfWeek.SATURDAY && jour != DayOfWeek.SUNDAY) {
                        disponibiliteRepository.save(new Disponibilite(null, generaliste.getId(), jour,
                                LocalTime.of(9, 0), LocalTime.of(12, 0), 30));
                    }
                }
                disponibiliteRepository.save(new Disponibilite(null, cardiologue.getId(), DayOfWeek.TUESDAY,
                        LocalTime.of(14, 0), LocalTime.of(17, 0), 30));
                disponibiliteRepository.save(new Disponibilite(null, cardiologue.getId(), DayOfWeek.THURSDAY,
                        LocalTime.of(14, 0), LocalTime.of(17, 0), 30));

                ordonnanceRepository.save(new Ordonnance(null, 1L, generaliste.getId(), LocalDate.of(2026, 10, 1),
                        "Médicament fictif A 500 mg - 2 fois par jour - 7 jours", "À prendre après les repas"));
            }
            // Créneaux des 14 prochains jours (les créneaux déjà existants ne sont pas dupliqués)
            medecinRepository.findAll().forEach(m -> planningService.genererCreneaux(m.getId(), 14));
        };
    }
}
