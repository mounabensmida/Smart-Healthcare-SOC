package tn.smarthealthcare.portail.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.portail.entities.HistoriqueRendezVous;

import java.util.List;

public interface HistoriqueRendezVousRepository extends JpaRepository<HistoriqueRendezVous, Long> {
    List<HistoriqueRendezVous> findByRendezVousIdOrderByDate(Long rendezVousId);
}
