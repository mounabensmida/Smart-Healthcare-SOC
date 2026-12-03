package tn.smarthealthcare.orchestrateur.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.orchestrateur.entities.PriseEnCharge;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PriseEnChargeRepository extends JpaRepository<PriseEnCharge, Long> {
    List<PriseEnCharge> findAllByOrderByDateReceptionDesc();

    /** Prises en charge d'une journée (de minuit à minuit). */
    List<PriseEnCharge> findByDateReceptionBetweenOrderByDateReceptionDesc(LocalDateTime debut, LocalDateTime fin);

    /** Dernière intervention ouverte du patient pour une action donnée (ambulance ou rendez-vous), sur une période. */
    Optional<PriseEnCharge> findFirstByIdentifiantPatientAndActionAndStatutInterventionInAndDateReceptionBetweenOrderByDateReceptionDesc(
            String identifiantPatient, String action, Collection<String> statuts, LocalDateTime debut, LocalDateTime fin);

    /** Une alerte de la journée de démonstration a-t-elle déjà été rejouée ? */
    boolean existsByIdentifiantPatientAndDateReception(String identifiantPatient, LocalDateTime dateReception);

    List<PriseEnCharge> findByStatutInterventionIn(Collection<String> statuts);
}
