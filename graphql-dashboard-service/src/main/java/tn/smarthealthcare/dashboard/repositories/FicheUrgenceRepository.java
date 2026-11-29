package tn.smarthealthcare.dashboard.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dashboard.entities.FicheUrgence;

import java.util.List;

public interface FicheUrgenceRepository extends JpaRepository<FicheUrgence, Long> {
    List<FicheUrgence> findAllByOrderByDateDesc(Pageable pageable);

    List<FicheUrgence> findByPatientIdOrderByDateDesc(String patientId);
}
