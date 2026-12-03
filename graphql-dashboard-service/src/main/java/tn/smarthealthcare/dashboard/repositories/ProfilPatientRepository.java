package tn.smarthealthcare.dashboard.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dashboard.entities.ProfilPatient;

public interface ProfilPatientRepository extends JpaRepository<ProfilPatient, String> {
}
