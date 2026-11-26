package tn.smarthealthcare.dossier.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dossier.entities.ActeMedical;

import java.util.List;
import java.util.Optional;

public interface ActeMedicalRepository extends JpaRepository<ActeMedical, Long> {
    Optional<ActeMedical> findByReference(String reference);

    List<ActeMedical> findByIdentifiantPatientOrderByDateActeDesc(String identifiantPatient);
}
