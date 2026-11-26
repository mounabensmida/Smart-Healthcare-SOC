package tn.smarthealthcare.auth.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.auth.entities.Utilisateur;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByIdentifiant(String identifiant);
}
