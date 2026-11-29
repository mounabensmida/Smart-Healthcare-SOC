package tn.smarthealthcare.portail.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.portail.entities.DemandeAmbulance;

public interface DemandeAmbulanceRepository extends JpaRepository<DemandeAmbulance, Long> {
}
