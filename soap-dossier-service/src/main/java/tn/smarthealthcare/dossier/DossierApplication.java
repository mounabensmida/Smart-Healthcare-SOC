package tn.smarthealthcare.dossier;

import jakarta.xml.ws.Endpoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealthcare.dossier.entities.*;
import tn.smarthealthcare.dossier.repositories.*;
import tn.smarthealthcare.dossier.ws.DossierPatientService;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

@SpringBootApplication
public class DossierApplication {

    public static void main(String[] args) {
        SpringApplication.run(DossierApplication.class, args);
    }

    /** Données fictives de démonstration, puis publication du web service (comme ServerJWS du TP). */
    @Bean
    CommandLineRunner start(AssureRepository assureRepository, GarantieRepository garantieRepository,
                            ActeMedicalRepository acteRepository, FeuilleSoinsRepository feuilleRepository,
                            OperationRepository operationRepository, @Value("${dossier.ws.url}") String url) {
        return args -> {
            // Données créées seulement si la base est vide (base persistante avec Docker)
            if (assureRepository.count() == 0) {
                creerDonneesDemo(assureRepository, garantieRepository, feuilleRepository);
            }
            DossierPatientService service = new DossierPatientService(assureRepository, garantieRepository,
                    acteRepository, feuilleRepository, operationRepository);
            Endpoint.publish(url, service);
            System.out.println("Web service SOAP déployé sur " + url);
            System.out.println("WSDL : " + url.replace("0.0.0.0", "localhost") + "?wsdl");
        };
    }

    private void creerDonneesDemo(AssureRepository assureRepository, GarantieRepository garantieRepository,
                                  FeuilleSoinsRepository feuilleRepository) {
        // Garanties : CNAM publique 80 %, CNAM privée 80 % (pas de kiné ni dentaire), mutuelle 90 %
        for (LettreCle l : LettreCle.values()) {
            garantieRepository.save(new Garantie(null, "CNAM-PUBLIQUE", l, l == LettreCle.D ? 50 : 80, 0));
            garantieRepository.save(new Garantie(null, "MUTUELLE", l, 90, 1500));
            if (l != LettreCle.AMK && l != LettreCle.D) {
                garantieRepository.save(new Garantie(null, "CNAM-PRIVEE", l, 80, 600));
            }
            // système de remboursement : 50 %, plafond annuel 450 DT
            garantieRepository.save(new Garantie(null, "CNAM-REMBOURSEMENT", l, 50, 450));
        }

        // Assurés fictifs : un cas par motif de refus
        assureRepository.save(new Assure(null, "100000000001", "12345678/42", Filiere.PRIVEE, "CNAM-PRIVEE", date(2027, 12, 31), true));
        assureRepository.save(new Assure(null, "100000000002", "23456789/17", Filiere.PUBLIQUE, "CNAM-PUBLIQUE", date(2026, 6, 30), true));   // droits expirés
        assureRepository.save(new Assure(null, "100000000003", "34567890/05", Filiere.REMBOURSEMENT, "CNAM-REMBOURSEMENT", date(2027, 12, 31), true)); // plafond atteint
        assureRepository.save(new Assure(null, "100000000004", "45678901/33", Filiere.PUBLIQUE, "CNAM-PUBLIQUE", date(2027, 12, 31), false)); // suspendu

        // Patient 100000000003 : 450 DT déjà remboursés cette année (plafond atteint)
        feuilleRepository.save(new FeuilleSoins(null, "FS-DEMO", "100000000003", "CNAM-REMBOURSEMENT",
                StatutFeuille.VALIDEE, 900, 450, new Date(), "demo", null));
    }

    private static Date date(int annee, int mois, int jour) {
        return Date.from(LocalDate.of(annee, mois, jour).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
