package tn.smarthealthcare.dossier;

import jakarta.xml.ws.Endpoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealthcare.dossier.repositories.*;
import tn.smarthealthcare.dossier.ws.DossierPatientService;

@SpringBootApplication
public class DossierApplication {

    public static void main(String[] args) {
        SpringApplication.run(DossierApplication.class, args);
    }

    /** Données fictives de démonstration (voir DonneesDemo), puis publication du web service (comme ServerJWS du TP). */
    @Bean
    CommandLineRunner start(AssureRepository assureRepository, GarantieRepository garantieRepository,
                            ActeMedicalRepository acteRepository, FeuilleSoinsRepository feuilleRepository,
                            OperationRepository operationRepository, @Value("${dossier.ws.url}") String url) {
        return args -> {
            // Éléments manquants ajoutés au démarrage (base neuve ou base persistante avec Docker)
            DonneesDemo.charger(assureRepository, garantieRepository, feuilleRepository);
            DossierPatientService service = new DossierPatientService(assureRepository, garantieRepository,
                    acteRepository, feuilleRepository, operationRepository);
            Endpoint.publish(url, service);
            System.out.println("Web service SOAP déployé sur " + url);
            System.out.println("WSDL : " + url.replace("0.0.0.0", "localhost") + "?wsdl");
        };
    }
}
