package tn.smarthealthcare.orchestrateur;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealthcare.orchestrateur.client.TelemetrieClient;

@SpringBootApplication
public class OrchestrateurApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrchestrateurApplication.class, args);
    }

    /** Au démarrage : l'orchestrateur s'abonne aux alertes du service gRPC. */
    @Bean
    CommandLineRunner start(TelemetrieClient telemetrieClient) {
        return args -> telemetrieClient.ecouter();
    }
}
