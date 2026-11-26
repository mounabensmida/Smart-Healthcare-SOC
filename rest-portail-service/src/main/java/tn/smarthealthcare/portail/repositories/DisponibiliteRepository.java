package tn.smarthealthcare.portail.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.portail.entities.Disponibilite;

import java.util.List;

public interface DisponibiliteRepository extends JpaRepository<Disponibilite, Long> {
    List<Disponibilite> findByMedecinId(Long medecinId);
}
