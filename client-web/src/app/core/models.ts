// Types des données renvoyées par les services (via la Gateway). Toutes les données sont fictives.

export type Role = 'PATIENT' | 'MEDECIN' | 'ADMINISTRATEUR';

export interface Page<T> {
  content: T[];
  totalElements: number;
}

// ------------------------------------------------------------------ REST (portail patient)
export interface Patient {
  id: number;
  compte: string;
  identifiantPatient: string;
  matriculeAssure: string;
  nom: string;
  prenom: string;
  email: string;
  telephone: string;
  adresse: string;
}

export interface Medecin {
  id: number;
  nom: string;
  specialite: string;
}

export interface Creneau {
  id: number;
  medecinId: number;
  debut: string;
  fin: string;
  statut: string;
}

export interface RendezVous {
  id: number;
  medecinId: number;
  debut: string;
  motif: string;
  statut: 'EN_ATTENTE' | 'CONFIRME' | 'ANNULE' | 'TERMINE';
  statutAssurance: string;
  montantRembourse: number;
}

export interface Ordonnance {
  id: number;
  medecinId: number;
  date: string;
  medicaments: string;
  instructions: string;
}

export interface Notification {
  id: number;
  message: string;
  date: string;
}

// ------------------------------------------------------------------ GraphQL (tableau de bord médical)
export interface PatientDossier {
  id: string;
  nom: string;
  prenom: string;
  service: string;
  pathologie: string;
  niveauRisque: 'FAIBLE' | 'MOYEN' | 'ELEVE';
  constantes?: { frequenceCardiaque: number; saturationO2: number; temperature: number; date: string }[];
  alertes?: { type: string; niveau: string; message: string; date: string }[];
  traitements?: { medicament: string; posologie: string }[];
  historiqueSoins?: { date: string; type: string; description: string }[];
  fichesUrgence?: { type: string; niveau?: string; message?: string; droits: string; action: string; reference: string; date: string }[];
  profil?: Profil | null;
}

export interface Constante {
  frequenceCardiaque: number;
  saturationO2: number;
  temperature: number;
  date: string;
}

/** Fiche d'identité médicale (données fictives). */
export interface Profil {
  dateNaissance: string;
  age: number;
  sexe: 'F' | 'M';
  groupeSanguin: string;
  allergies: string;
  antecedents: string;
  ville: string;
  adresse: string;
  telephone: string;
  contactUrgence: string;
  medecinTraitant: string;
}

/** Mur de surveillance : dernière mesure et valeurs récentes de chaque patient. */
export interface Surveillance {
  patient: { id: string; nom: string; prenom: string; service: string; niveauRisque: 'FAIBLE' | 'MOYEN' | 'ELEVE';
    profil: { age: number; sexe: 'F' | 'M'; ville: string } | null };
  derniere: Constante | null;
  frequences: number[];
  saturations: number[];
}

// ------------------------------------------------------------------ SOAP (dossier patient, assurance)
export interface ResultatDroits {
  eligible: boolean;
  priseEnCharge: string;
  montantActe: number;
  taux: number;
  montantRembourse: number;
  motifs: string[];
}

export interface OperationJournal {
  dateOperation: string;
  utilisateur: string;
  type: string;
  reference: string;
}

// ------------------------------------------------------------------ orchestrateur (partie A)
export interface PriseEnCharge {
  id: number;
  identifiantPatient: string;
  typeAlerte: string;
  niveau: string;
  message: string;
  droits: string;
  motifsRefus: string;
  montantRembourse: number;
  action: string;
  reference: string;
  ficheId: string | null;
  etat: 'TERMINEE' | 'PARTIELLE';
  erreurs: string;
  dateReception: string;
  dateFin: string | null;
  // ENVOYEE, EN_ROUTE, SUR_PLACE, CLOTUREE (ambulance), PROGRAMME (rendez-vous), ECHEC ou RATTACHEE
  statutIntervention: string | null;
  interventionId: number | null;
  dateCloture: string | null;
}

/** Disponibilité des services, vue par l'orchestrateur. */
export type EtatServices = Record<string, boolean>;
