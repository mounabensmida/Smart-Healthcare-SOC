import { HttpErrorResponse } from '@angular/common/http';

/** Transforme une erreur HTTP en phrase claire pour l'utilisateur (sans détail technique). */
export function messageErreur(erreur: unknown): string {
  if (erreur instanceof HttpErrorResponse) {
    const corps = erreur.error;
    const detail = typeof corps === 'object' && corps !== null ? corps.message : null;
    switch (erreur.status) {
      case 0: return 'Le serveur est injoignable. Vérifiez que la plateforme est démarrée.';
      case 401: return 'Identifiant ou mot de passe incorrect, ou session expirée.';
      case 403: return "Vous n'avez pas accès à cette fonction.";
      case 404: return detail ?? 'Élément introuvable.';
      case 409: return detail ?? 'Ce créneau vient d\'être réservé. Choisissez-en un autre.';
      case 502:   // nginx n'atteint pas la Gateway : en général, la plateforme est encore en train de démarrer
      case 504: return 'La plateforme démarre encore (environ 1 minute après le lancement). Réessayez dans quelques secondes.';
      case 503: return detail ??'Ce service est momentanément indisponible.';
      default: return detail ?? 'Une erreur est survenue. Réessayez.';
    }
  }
  return erreur instanceof Error ? erreur.message : 'Une erreur est survenue. Réessayez.';
}

/** Libellés lisibles des codes renvoyés par les services. */
export const LIBELLES: Record<string, string> = {
  CRISE_CARDIAQUE: 'Crise cardiaque',
  DETRESSE_RESPIRATOIRE: 'Détresse respiratoire',
  CHUTE: 'Chute',
  FIEVRE: 'Fièvre',
  CRITIQUE: 'Critique',
  ATTENTION: 'Attention',
  ELIGIBLE: 'Éligible',
  REFUSE: 'Refusé',
  NON_VERIFIES: 'Non vérifiés',
  EN_ATTENTE: 'En attente',
  CONFIRME: 'Confirmé',
  ANNULE: 'Annulé',
  TERMINE: 'Terminé',
  TERMINEE: 'Terminée',
  PARTIELLE: 'Partielle',
  AMBULANCE: 'Ambulance',
  RENDEZ_VOUS: 'Rendez-vous',
  FAIBLE: 'Faible',
  MOYEN: 'Moyen',
  ELEVE: 'Élevé',
  DROITS_EXPIRES: 'Droits expirés',
  PLAFOND_DEPASSE: 'Plafond dépassé',
  PATIENT_NON_ELIGIBLE: 'Patient non éligible',
  PRESTATION_NON_COUVERTE: 'Prestation non couverte',
  INFORMATIONS_INVALIDES: 'Informations invalides',
  ENVOYEE: 'Ambulance envoyée',
  EN_ROUTE: 'En route',
  SUR_PLACE: 'Sur place',
  CLOTUREE: 'Clôturée',
  PROGRAMME: 'Rendez-vous programmé',
  ECHEC: 'Non déclenchée',
  RATTACHEE: 'Rattachée'
};

export function libelle(code: string | null | undefined): string {
  return code ? (LIBELLES[code] ?? code) : '';
}
