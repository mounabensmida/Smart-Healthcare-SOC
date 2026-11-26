package tn.smarthealthcare.dossier.entities;

/**
 * Lettres-clés de cotation des actes médicaux, avec leur valeur unitaire fictive (en dinars).
 * Montant d'un acte = valeur de la lettre-clé x coefficient (ex : K 20 = 2.5 x 20 = 50 DT).
 */
public enum LettreCle {
    C(35),    // consultation généraliste
    CS(50),   // consultation spécialiste
    V(45),    // visite à domicile
    K(2.5),   // actes de spécialité
    Z(2),     // radiologie
    B(0.3),   // biologie
    AMI(5),   // actes infirmiers
    AMK(6),   // kinésithérapie
    D(8);     // dentaire

    private final double valeur;

    LettreCle(double valeur) {
        this.valeur = valeur;
    }

    public double getValeur() {
        return valeur;
    }
}
