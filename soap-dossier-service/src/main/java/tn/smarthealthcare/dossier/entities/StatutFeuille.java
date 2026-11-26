package tn.smarthealthcare.dossier.entities;

/**
 * Statuts d'une feuille de soins et transitions autorisées :
 * BROUILLON -> EMISE -> VALIDEE ou REJETEE, et REJETEE -> BROUILLON (correction).
 */
public enum StatutFeuille {
    BROUILLON, EMISE, VALIDEE, REJETEE;

    public boolean peutPasserA(StatutFeuille nouveau) {
        switch (this) {
            case BROUILLON: return nouveau == EMISE;
            case EMISE:     return nouveau == VALIDEE || nouveau == REJETEE;
            case REJETEE:   return nouveau == BROUILLON;
            default:        return false; // VALIDEE est un état final
        }
    }
}
