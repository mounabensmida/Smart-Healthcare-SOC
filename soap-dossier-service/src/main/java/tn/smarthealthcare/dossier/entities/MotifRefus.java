package tn.smarthealthcare.dossier.entities;

/** Motifs de refus de prise en charge retournés par verifierDroitsCNAM. */
public enum MotifRefus {
    DROITS_EXPIRES,
    PRESTATION_NON_COUVERTE,
    PLAFOND_DEPASSE,
    PATIENT_NON_ELIGIBLE,
    INFORMATIONS_INVALIDES
}
