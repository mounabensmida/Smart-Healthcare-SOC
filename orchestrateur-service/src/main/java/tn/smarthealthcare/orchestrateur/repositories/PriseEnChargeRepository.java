package tn.smarthealthcare.orchestrateur.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.orchestrateur.entities.PriseEnCharge;

import java.util.List;

public interface PriseEnChargeRepository extends JpaRepository<PriseEnCharge, Long> {
    List<PriseEnCharge> findAllByOrderByDateReceptionDesc();
}
