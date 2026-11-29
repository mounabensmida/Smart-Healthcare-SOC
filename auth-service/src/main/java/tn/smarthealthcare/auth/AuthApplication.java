package tn.smarthealthcare.auth;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.smarthealthcare.auth.entities.Utilisateur;
import tn.smarthealthcare.auth.repositories.UtilisateurRepository;

@SpringBootApplication
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }

    /** Comptes fictifs de démonstration (mot de passe commun : Demo2026!). */
    @Bean
    CommandLineRunner start(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            String mdp = passwordEncoder.encode("Demo2026!");
            if (utilisateurRepository.count() == 0) {   // sinon : comptes déjà créés (base persistante)
                utilisateurRepository.save(new Utilisateur(null, "patient01", mdp, "PATIENT"));
                utilisateurRepository.save(new Utilisateur(null, "patient02", mdp, "PATIENT"));
                utilisateurRepository.save(new Utilisateur(null, "patient03", mdp, "PATIENT"));
                utilisateurRepository.save(new Utilisateur(null, "medecin01", mdp, "MEDECIN"));
                utilisateurRepository.save(new Utilisateur(null, "medecin02", mdp, "MEDECIN"));
                utilisateurRepository.save(new Utilisateur(null, "admin01", mdp, "ADMINISTRATEUR"));
            }
            // Compte technique de l'orchestrateur (partie A), ajouté aussi si la base existe déjà
            if (utilisateurRepository.findByIdentifiant("orchestrateur").isEmpty()) {
                utilisateurRepository.save(new Utilisateur(null, "orchestrateur", mdp, "ADMINISTRATEUR"));
            }
            utilisateurRepository.findAll().forEach(u -> System.out.println(u.getIdentifiant() + " : " + u.getRole()));
        };
    }
}
