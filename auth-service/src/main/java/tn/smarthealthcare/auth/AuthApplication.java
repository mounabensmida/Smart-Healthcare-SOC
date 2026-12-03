package tn.smarthealthcare.auth;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.smarthealthcare.auth.entities.Utilisateur;
import tn.smarthealthcare.auth.repositories.UtilisateurRepository;

import java.util.LinkedHashMap;
import java.util.Map;

@SpringBootApplication
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }

    /**
     * Comptes fictifs de démonstration (mot de passe commun : Demo2026!) : 20 patients, 3 médecins,
     * 1 administrateur et le compte technique de l'orchestrateur (partie A).
     * Chaque compte manquant est ajouté au démarrage, même si la base existe déjà.
     */
    @Bean
    CommandLineRunner start(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            Map<String, String> comptes = new LinkedHashMap<>();
            for (int i = 1; i <= 20; i++) {
                comptes.put(String.format("patient%02d", i), "PATIENT");
            }
            for (int i = 1; i <= 3; i++) {
                comptes.put(String.format("medecin%02d", i), "MEDECIN");
            }
            comptes.put("admin01", "ADMINISTRATEUR");
            comptes.put("orchestrateur", "ADMINISTRATEUR");

            String mdp = passwordEncoder.encode("Demo2026!");
            comptes.forEach((identifiant, role) -> {
                if (utilisateurRepository.findByIdentifiant(identifiant).isEmpty()) {
                    utilisateurRepository.save(new Utilisateur(null, identifiant, mdp, role));
                }
            });
            System.out.println(utilisateurRepository.count() + " comptes de démonstration");
        };
    }
}
