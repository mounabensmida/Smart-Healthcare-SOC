package tn.smarthealthcare.portail.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.portail.entities.Patient;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByCompte(String compte);
}
