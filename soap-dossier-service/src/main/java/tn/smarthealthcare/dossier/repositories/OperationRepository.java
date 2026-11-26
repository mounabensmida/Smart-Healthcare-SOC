package tn.smarthealthcare.dossier.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.dossier.entities.Operation;

import java.util.List;

public interface OperationRepository extends JpaRepository<Operation, Long> {
    List<Operation> findByUtilisateurOrderByDateOperationDesc(String utilisateur);

    List<Operation> findAllByOrderByDateOperationDesc();
}
