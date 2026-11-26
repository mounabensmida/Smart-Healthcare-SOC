package tn.smarthealthcare.portail.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealthcare.portail.entities.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByDestinataireOrderByDateDesc(String destinataire);
}
