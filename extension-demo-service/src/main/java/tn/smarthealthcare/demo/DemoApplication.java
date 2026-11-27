package tn.smarthealthcare.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Service de démonstration : prouve qu'un nouveau microservice s'ajoute sans modifier les autres. */
@SpringBootApplication
@RestController
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

    @GetMapping("/api/extension/ping")
    public Map<String, String> ping(@RequestHeader(value = "X-Utilisateur", defaultValue = "anonyme") String utilisateur) {
        return Map.of("service", "extension-demo-service", "statut", "OK", "utilisateur", utilisateur);
    }
}
