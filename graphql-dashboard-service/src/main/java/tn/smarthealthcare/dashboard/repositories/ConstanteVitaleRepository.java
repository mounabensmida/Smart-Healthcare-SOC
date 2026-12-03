package tn.smarthealthcare.dashboard.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dashboard.entities.ConstanteVitale;

import java.time.LocalDateTime;
import java.util.List;

public interface ConstanteVitaleRepository extends JpaRepository<ConstanteVitale, Long> {
    List<ConstanteVitale> findByPatientIdOrderByDateDesc(String patientId, Pageable pageable);

    void deleteByDateBefore(LocalDateTime limite);
}
