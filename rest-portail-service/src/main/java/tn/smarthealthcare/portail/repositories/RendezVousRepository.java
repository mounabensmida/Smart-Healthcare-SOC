package tn.smarthealthcare.portail.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.smarthealthcare.portail.entities.RendezVous;
import tn.smarthealthcare.portail.entities.StatutRendezVous;

import java.time.LocalDateTime;
import java.util.List;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {

    /** Recherche par date (période), médecin et statut ; patientId limite aux rendez-vous d'un patient. */
    @Query("select r from RendezVous r where (:patientId is null or r.patientId = :patientId) "
            + "and (:medecinId is null or r.medecinId = :medecinId) and (:statut is null or r.statut = :statut) "
            + "and r.debut >= :du and r.debut < :au order by r.debut")
    Page<RendezVous> rechercher(Long patientId, Long medecinId, StatutRendezVous statut,
                                LocalDateTime du, LocalDateTime au, Pageable pageable);

    /** Rendez-vous dont la vérification d'assurance n'a pas pu être faite (service SOAP indisponible). */
    List<RendezVous> findByStatutAndStatutAssurance(StatutRendezVous statut, String statutAssurance);
}
