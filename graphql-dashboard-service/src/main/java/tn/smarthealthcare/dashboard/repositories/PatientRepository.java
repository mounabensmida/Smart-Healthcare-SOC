package tn.smarthealthcare.dashboard.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.smarthealthcare.dashboard.entities.NiveauRisque;
import tn.smarthealthcare.dashboard.entities.Patient;

import java.util.List;

public interface PatientRepository extends JpaRepository<Patient, String> {

    /** Filtrage dynamique : un critère null est ignoré. */
    @Query("select p from Patient p where (:service is null or p.service = :service)"
            + " and (:pathologie is null or p.pathologie = :pathologie)"
            + " and (:niveauRisque is null or p.niveauRisque = :niveauRisque)")
    List<Patient> rechercher(String service, String pathologie, NiveauRisque niveauRisque);
}
