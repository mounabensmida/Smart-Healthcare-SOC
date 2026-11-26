package tn.smarthealthcare.portail.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.smarthealthcare.portail.entities.Creneau;
import tn.smarthealthcare.portail.entities.StatutCreneau;

import java.time.LocalDateTime;

public interface CreneauRepository extends JpaRepository<Creneau, Long> {

    boolean existsByMedecinIdAndDebut(Long medecinId, LocalDateTime debut);

    /** Recherche avec filtres optionnels (médecin, statut) sur une période. */
    @Query("select c from Creneau c where (:medecinId is null or c.medecinId = :medecinId) "
            + "and (:statut is null or c.statut = :statut) and c.debut >= :du and c.debut < :au order by c.debut")
    Page<Creneau> rechercher(Long medecinId, StatutCreneau statut, LocalDateTime du, LocalDateTime au, Pageable pageable);
}
