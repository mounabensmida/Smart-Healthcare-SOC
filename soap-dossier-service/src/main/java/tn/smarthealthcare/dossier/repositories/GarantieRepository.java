package tn.smarthealthcare.dossier.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dossier.entities.Garantie;
import tn.smarthealthcare.dossier.entities.LettreCle;

import java.util.Optional;

public interface GarantieRepository extends JpaRepository<Garantie, Long> {
    Optional<Garantie> findByPriseEnChargeAndLettreCle(String priseEnCharge, LettreCle lettreCle);

    boolean existsByPriseEnCharge(String priseEnCharge);
}
