package tn.smarthealthcare.portail.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.portail.entities.Ordonnance;

public interface OrdonnanceRepository extends JpaRepository<Ordonnance, Long> {
    Page<Ordonnance> findByPatientIdOrderByDateDesc(Long patientId, Pageable pageable);
}
