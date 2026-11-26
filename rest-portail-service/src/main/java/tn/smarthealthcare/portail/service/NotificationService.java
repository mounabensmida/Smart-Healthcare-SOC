package tn.smarthealthcare.portail.service;

/**
 * Envoi de notifications. L'implémentation actuelle est simulée (NotificationSimulee) ;
 * un vrai service (e-mail, SMS) pourra être ajouté en écrivant une autre implémentation,
 * sans modifier le code qui envoie les notifications.
 */
public interface NotificationService {
    void envoyer(String destinataire, String message);
}
