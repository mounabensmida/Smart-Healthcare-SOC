package tn.smarthealthcare.dossier.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.smarthealthcare.dossier.entities.FeuilleSoins;
import tn.smarthealthcare.dossier.entities.StatutFeuille;

import java.util.List;
import java.util.Optional;

public interface FeuilleSoinsRepository extends JpaRepository<FeuilleSoins, Long> {
    Optional<FeuilleSoins> findByNumero(String numero);

    List<FeuilleSoins> findByIdentifiantPatientAndStatutIn(String identifiantPatient, List<StatutFeuille> statuts);

    /** Total déjà remboursé à un patient par une prise en charge (pour vérifier le plafond). */
    @Query("select coalesce(sum(f.montantRembourse), 0) from FeuilleSoins f "
            + "where f.identifiantPatient = ?1 and f.priseEnCharge = ?2 and f.statut in ?3")
    double totalRembourse(String identifiantPatient, String priseEnCharge, List<StatutFeuille> statuts);
}
