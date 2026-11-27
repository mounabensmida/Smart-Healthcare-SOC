package tn.smarthealthcare.dashboard.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dashboard.entities.Soin;

import java.util.List;

public interface SoinRepository extends JpaRepository<Soin, Long> {
    List<Soin> findByPatientIdOrderByDateDesc(String patientId);
}
