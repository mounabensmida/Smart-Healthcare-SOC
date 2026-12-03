import { libelle } from './erreurs';
import { PriseEnCharge } from './models';

/** Règles d'affichage des urgences, sans dépendance à Angular (testées dans urgences.spec.ts). */

export const STATUTS_ACTIFS = ['ENVOYEE', 'EN_ROUTE', 'SUR_PLACE', 'PROGRAMME'];

export interface Intervention {
  pec: PriseEnCharge;
  associees: PriseEnCharge[];   // alertes arrivées pendant l'intervention (rattachées)
}

export function estActive(p: PriseEnCharge): boolean {
  return STATUTS_ACTIFS.includes(p.statutIntervention ?? '');
}

/**
 * Une intervention par patient : chaque prise en charge « principale » regroupe ses alertes rattachées.
 * Ordre de la file : interventions en cours d'abord, critiques avant les autres, puis les plus récentes.
 */
export function interventions(liste: PriseEnCharge[]): Intervention[] {
  const principales = liste.filter(p => p.statutIntervention !== 'RATTACHEE');
  return principales
    .map(pec => ({ pec, associees: liste.filter(a => a.interventionId === pec.id) }))
    .sort((a, b) =>
      Number(estActive(b.pec)) - Number(estActive(a.pec))
      || Number(b.pec.niveau === 'CRITIQUE') - Number(a.pec.niveau === 'CRITIQUE')
      || b.pec.dateReception.localeCompare(a.pec.dateReception));
}

/** Étapes du suivi de l'ambulance et index de l'étape atteinte (-1 si non déclenchée). */
export function suiviAmbulance(p: PriseEnCharge): { etapes: string[]; atteinte: number } {
  const etapes = ['Alerte reçue', 'Ambulance envoyée', 'En route', 'Sur place', 'Clôturée'];
  const index: Record<string, number> = { ENVOYEE: 1, EN_ROUTE: 2, SUR_PLACE: 3, CLOTUREE: 4 };
  return { etapes, atteinte: p.statutIntervention === 'ECHEC' ? 0 : (index[p.statutIntervention ?? ''] ?? 0) };
}

/** « à l'instant », « il y a 4 min », « il y a 1 h 05 ». */
export function ilYA(date: string, maintenant: number): string {
  const secondes = Math.max(0, Math.floor((maintenant - new Date(date).getTime()) / 1000));
  if (secondes < 45) return "à l'instant";
  const minutes = Math.round(secondes / 60);
  if (minutes < 60) return `il y a ${minutes} min`;
  return `il y a ${Math.floor(minutes / 60)} h ${String(minutes % 60).padStart(2, '0')}`;
}

/** Couverture d'assurance, en une phrase discrète (vide si couverte). */
export function couverture(p: PriseEnCharge): string {
  if (p.droits === 'REFUSE') {
    const motifs = p.motifsRefus ? p.motifsRefus.split(',').map(libelle).join(', ').toLowerCase() : 'refus';
    return `Non couvert (${motifs})`;
  }
  return p.droits === 'NON_VERIFIES' ? 'Couverture non vérifiée' : '';
}

/** Durée de traitement par l'orchestrateur, en millisecondes. */
export function duree(p: PriseEnCharge): number | null {
  return p.dateFin ? new Date(p.dateFin).getTime() - new Date(p.dateReception).getTime() : null;
}

export interface EtapeTrace {
  titre: string;
  service: string;
  operation: string;
  resultat: string;
  etat: 'ok' | 'ko' | 'neutre';
}

/** Trace technique d'une prise en charge (écran Supervision) : les 4 étapes du workflow. */
export function traceWorkflow(p: PriseEnCharge): EtapeTrace[] {
  const rattachee = p.statutIntervention === 'RATTACHEE';
  const droits: EtapeTrace = rattachee
    ? { titre: 'Droits d\'assurance', service: 'Dossier patient (SOAP)', operation: 'verifierDroitsCNAM',
        resultat: `Non requis : intervention n° ${p.interventionId} déjà en cours`, etat: 'neutre' }
    : { titre: 'Droits d\'assurance', service: 'Dossier patient (SOAP)', operation: 'verifierDroitsCNAM',
        resultat: p.droits === 'ELIGIBLE' ? `Éligible, ${p.montantRembourse.toFixed(2)} DT pris en charge`
          : p.droits === 'REFUSE' ? `Refusé : ${p.motifsRefus.split(',').map(libelle).join(', ')}`
          : 'Non vérifiés : service indisponible',
        etat: p.droits === 'NON_VERIFIES' ? 'ko' : 'ok' };
  const ambulance = p.action === 'AMBULANCE';
  const action: EtapeTrace = {
    titre: ambulance ? 'Envoi de l\'ambulance' : 'Rendez-vous d\'urgence',
    service: 'Portail patient (REST)',
    operation: ambulance ? 'POST /api/urgences/ambulances' : 'POST /api/urgences/rendez-vous',
    resultat: rattachee ? `Aucune nouvelle action : rattachée à ${p.reference}`
      : p.reference === 'ECHEC' ? 'Échec : action non déclenchée' : `${p.reference} créé`,
    etat: rattachee ? 'neutre' : p.reference === 'ECHEC' ? 'ko' : 'ok'
  };
  return [
    { titre: 'Réception de l\'alerte', service: 'Télémétrie (gRPC)', operation: 'SuivreAlertes (streaming serveur)',
      resultat: `${libelle(p.typeAlerte)} : ${p.message}`, etat: 'ok' },
    droits,
    action,
    { titre: 'Fiche d\'urgence', service: 'Tableau de bord (GraphQL)', operation: 'mutation creerFicheUrgence',
      resultat: p.ficheId ? `Fiche n° ${p.ficheId} publiée` : 'Non publiée : service indisponible',
      etat: p.ficheId ? 'ok' : 'ko' }
  ];
}
