package tn.smarthealthcare.dossier.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dossier.entities.Assure;

import java.util.Optional;

public interface AssureRepository extends JpaRepository<Assure, Long> {
    Optional<Assure> findByIdentifiantPatient(String identifiantPatient);
}
