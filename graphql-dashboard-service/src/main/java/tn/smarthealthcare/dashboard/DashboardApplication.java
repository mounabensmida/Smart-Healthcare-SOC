package tn.smarthealthcare.dashboard;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealthcare.dashboard.entities.*;
import tn.smarthealthcare.dashboard.repositories.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@SpringBootApplication
public class DashboardApplication {

    public static void main(String[] args) {
        SpringApplication.run(DashboardApplication.class, args);
    }

    /** Données fictives de démonstration, créées seulement si la base est vide. */
    @Bean
    CommandLineRunner start(PatientRepository patientRepository, ConstanteVitaleRepository constanteRepository,
                            AlerteRepository alerteRepository, TraitementRepository traitementRepository,
                            SoinRepository soinRepository) {
        return args -> {
            if (patientRepository.count() > 0) return;

            // mêmes identifiants patients que le service SOAP
            patientRepository.save(new Patient("100000000001", "Fictif", "Patient Un", "Cardiologie", "Hypertension", NiveauRisque.ELEVE));
            patientRepository.save(new Patient("100000000002", "Fictif", "Patient Deux", "Pneumologie", "Asthme", NiveauRisque.MOYEN));
            patientRepository.save(new Patient("100000000003", "Fictif", "Patient Trois", "Cardiologie", "Insuffisance cardiaque", NiveauRisque.ELEVE));
            patientRepository.save(new Patient("100000000004", "Fictif", "Patient Quatre", "Médecine générale", "Diabète", NiveauRisque.FAIBLE));

            LocalDateTime maintenant = LocalDateTime.now();
            String[] ids = {"100000000001", "100000000002", "100000000003", "100000000004"};
            for (String id : ids) {
                for (int i = 0; i < 5; i++) {   // une mesure par heure sur les 5 dernières heures
                    constanteRepository.save(new ConstanteVitale(null, id, 70 + i * 3, 97 - i % 2, 36.8 + i * 0.1,
                            maintenant.minusHours(i)));
                }
            }

            alerteRepository.save(new Alerte(null, "100000000001", TypeAlerte.CRISE_CARDIAQUE, NiveauAlerte.CRITIQUE,
                    "Fréquence cardiaque 135 bpm", maintenant.minusMinutes(30)));
            alerteRepository.save(new Alerte(null, "100000000002", TypeAlerte.DETRESSE_RESPIRATOIRE, NiveauAlerte.CRITIQUE,
                    "Saturation O2 87 %", maintenant.minusHours(2)));
            alerteRepository.save(new Alerte(null, "100000000003", TypeAlerte.FIEVRE, NiveauAlerte.ATTENTION,
                    "Température 39,4 °C", maintenant.minusDays(1)));

            traitementRepository.save(new Traitement(null, "100000000001", "Médicament A 5 mg", "1 comprimé le matin", true));
            traitementRepository.save(new Traitement(null, "100000000001", "Médicament B 75 mg", "1 comprimé le soir", true));
            traitementRepository.save(new Traitement(null, "100000000001", "Médicament C 500 mg", "terminé", false));
            traitementRepository.save(new Traitement(null, "100000000002", "Inhalateur D", "2 bouffées si besoin", true));
            traitementRepository.save(new Traitement(null, "100000000003", "Médicament E 40 mg", "1 comprimé par jour", true));
            traitementRepository.save(new Traitement(null, "100000000004", "Médicament F 850 mg", "2 fois par jour", true));

            for (String id : ids) {
                for (int i = 1; i <= 8; i++) {   // 8 soins par patient, un par mois
                    soinRepository.save(new Soin(null, id, LocalDate.now().minusMonths(i),
                            i % 2 == 0 ? "Consultation" : "Examen", "Soin fictif n°" + i));
                }
            }
        };
    }
}
