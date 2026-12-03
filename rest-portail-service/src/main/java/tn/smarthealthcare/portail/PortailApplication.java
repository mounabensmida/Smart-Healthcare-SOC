package tn.smarthealthcare.portail;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;
import tn.smarthealthcare.portail.repositories.*;
import tn.smarthealthcare.portail.service.PlanningService;

@SpringBootApplication
@EnableScheduling
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class PortailApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortailApplication.class, args);
    }

    /** Données fictives (voir DonneesDemo) : les comptes correspondent à auth-service, les IUP au service SOAP. */
    @Bean
    CommandLineRunner start(PatientRepository patientRepository, MedecinRepository medecinRepository,
                            DisponibiliteRepository disponibiliteRepository, OrdonnanceRepository ordonnanceRepository,
                            PlanningService planningService) {
        return args -> {
            // Éléments manquants ajoutés au démarrage (base neuve ou base persistante avec Docker)
            DonneesDemo.charger(patientRepository, medecinRepository, disponibiliteRepository, ordonnanceRepository);
            // Créneaux des 14 prochains jours (les créneaux déjà existants ne sont pas dupliqués)
            medecinRepository.findAll().forEach(m -> planningService.genererCreneaux(m.getId(), 14));
        };
    }
}
