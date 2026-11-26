package tn.smarthealthcare.portail.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.smarthealthcare.portail.entities.Notification;
import tn.smarthealthcare.portail.repositories.NotificationRepository;

import java.time.LocalDateTime;

/** Notification simulée : enregistrée en base (consultable via GET /api/notifications) et affichée en console. */
@Service
public class NotificationSimulee implements NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Override
    public void envoyer(String destinataire, String message) {
        notificationRepository.save(new Notification(null, destinataire, message, LocalDateTime.now()));
        System.out.println("[NOTIFICATION SIMULÉE] à " + destinataire + " : " + message);
    }
}
