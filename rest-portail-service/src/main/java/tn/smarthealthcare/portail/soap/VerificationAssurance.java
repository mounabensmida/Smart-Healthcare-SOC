package tn.smarthealthcare.portail.soap;

import java.util.List;

/**
 * Résultat de la vérification d'assurance, vu par le portail.
 * statut : ELIGIBLE, REFUSE, ou EN_ATTENTE si le service SOAP n'a pas répondu.
 */
public record VerificationAssurance(String statut, double montantRembourse, List<String> motifs) {
}
