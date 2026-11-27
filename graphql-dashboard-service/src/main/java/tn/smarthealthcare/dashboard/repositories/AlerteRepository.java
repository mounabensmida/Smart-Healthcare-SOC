package tn.smarthealthcare.dashboard.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dashboard.entities.Alerte;

import java.util.List;

public interface AlerteRepository extends JpaRepository<Alerte, Long> {
    List<Alerte> findByPatientIdOrderByDateDesc(String patientId, Pageable pageable);
}
