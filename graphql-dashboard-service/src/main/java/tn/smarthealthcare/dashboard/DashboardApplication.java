package tn.smarthealthcare.dashboard;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import tn.smarthealthcare.dashboard.repositories.*;

@SpringBootApplication
@EnableScheduling   // purge des anciennes constantes vitales
public class DashboardApplication {

    public static void main(String[] args) {
        SpringApplication.run(DashboardApplication.class, args);
    }

    /** Données fictives de démonstration (voir DonneesDemo) : les éléments manquants sont ajoutés au démarrage. */
    @Bean
    CommandLineRunner start(PatientRepository patientRepository, ProfilPatientRepository profilRepository,
                            ConstanteVitaleRepository constanteRepository, AlerteRepository alerteRepository,
                            TraitementRepository traitementRepository, SoinRepository soinRepository) {
        return args -> DonneesDemo.charger(patientRepository, profilRepository, constanteRepository, alerteRepository,
                traitementRepository, soinRepository);
    }
}
