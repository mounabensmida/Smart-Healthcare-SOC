package tn.smarthealthcare.portail.entities;

/**
 * Statuts d'un rendez-vous : EN_ATTENTE -> CONFIRME -> TERMINE, et annulation possible
 * depuis EN_ATTENTE ou CONFIRME.
 */
public enum StatutRendezVous {
    EN_ATTENTE, CONFIRME, ANNULE, TERMINE;

    public boolean peutPasserA(StatutRendezVous nouveau) {
        switch (this) {
            case EN_ATTENTE: return nouveau == CONFIRME || nouveau == ANNULE;
            case CONFIRME:   return nouveau == TERMINE || nouveau == ANNULE;
            default:         return false; // ANNULE et TERMINE sont des états finaux
        }
    }
}
