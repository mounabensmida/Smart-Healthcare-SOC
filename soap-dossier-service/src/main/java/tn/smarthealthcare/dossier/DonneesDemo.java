package tn.smarthealthcare.dossier;

import tn.smarthealthcare.dossier.entities.*;
import tn.smarthealthcare.dossier.repositories.AssureRepository;
import tn.smarthealthcare.dossier.repositories.FeuilleSoinsRepository;
import tn.smarthealthcare.dossier.repositories.GarantieRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/**
 * Données de démonstration FICTIVES : garanties et 20 assurés (mêmes identifiants que le portail et le tableau de bord).
 * Cas particuliers pour la démonstration : 100000000002 droits expirés, 100000000003 plafond atteint,
 * 100000000004 assuré suspendu. Au démarrage, chaque assuré manquant est ajouté.
 */
public class DonneesDemo {

    // identifiant patient, matricule CNAM, filière, prise en charge, fin des droits, actif
    static final String[][] ASSURES = {
            {"100000000001", "12345678/42", "PRIVEE", "CNAM-PRIVEE", "2027-12-31", "true"},
            {"100000000002", "23456789/17", "PUBLIQUE", "CNAM-PUBLIQUE", "2026-06-30", "true"},
            {"100000000003", "34567890/05", "REMBOURSEMENT", "CNAM-REMBOURSEMENT", "2027-12-31", "true"},
            {"100000000004", "45678901/33", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "false"},
            {"100000000005", "56789012/61", "PRIVEE", "CNAM-PRIVEE", "2027-06-30", "true"},
            {"100000000006", "67890123/08", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "true"},
            {"100000000007", "78901234/27", "PRIVEE", "CNAM-PRIVEE", "2028-03-31", "true"},
            {"100000000008", "89012345/14", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "true"},
            {"100000000009", "90123456/39", "REMBOURSEMENT", "CNAM-REMBOURSEMENT", "2027-12-31", "true"},
            {"100000000010", "01234567/52", "PRIVEE", "CNAM-PRIVEE", "2027-09-30", "true"},
            {"100000000011", "11223344/07", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "true"},
            {"100000000012", "22334455/45", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "true"},
            {"100000000013", "33445566/18", "REMBOURSEMENT", "CNAM-REMBOURSEMENT", "2027-12-31", "true"},
            {"100000000014", "44556677/36", "PRIVEE", "CNAM-PRIVEE", "2027-12-31", "true"},
            {"100000000015", "55667788/02", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "true"},
            {"100000000016", "66778899/44", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "true"},
            {"100000000017", "77889900/29", "PRIVEE", "CNAM-PRIVEE", "2028-01-31", "true"},
            {"100000000018", "88990011/13", "PUBLIQUE", "CNAM-PUBLIQUE", "2027-12-31", "true"},
            {"100000000019", "99001122/50", "REMBOURSEMENT", "CNAM-REMBOURSEMENT", "2027-12-31", "true"},
            {"100000000020", "10203040/31", "PRIVEE", "CNAM-PRIVEE", "2027-12-31", "true"}
    };

    static void charger(AssureRepository assureRepository, GarantieRepository garantieRepository,
                        FeuilleSoinsRepository feuilleRepository) {
        if (!garantieRepository.existsByPriseEnCharge("CNAM-PUBLIQUE")) {
            // Garanties : CNAM publique 80 %, CNAM privée 80 % (pas de kiné ni dentaire), mutuelle 90 %
            for (LettreCle l : LettreCle.values()) {
                garantieRepository.save(new Garantie(null, "CNAM-PUBLIQUE", l, l == LettreCle.D ? 50 : 80, 0));
                garantieRepository.save(new Garantie(null, "MUTUELLE", l, 90, 1500));
                if (l != LettreCle.AMK && l != LettreCle.D) {
                    garantieRepository.save(new Garantie(null, "CNAM-PRIVEE", l, 80, 600));
                }
                // système de remboursement : 50 %, plafond annuel 450 DT
                garantieRepository.save(new Garantie(null, "CNAM-REMBOURSEMENT", l, 50, 450));
            }
        }
        for (String[] a : ASSURES) {
            if (assureRepository.findByIdentifiantPatient(a[0]).isEmpty()) {
                assureRepository.save(new Assure(null, a[0], a[1], Filiere.valueOf(a[2]), a[3], date(a[4]),
                        Boolean.parseBoolean(a[5])));
                if (a[0].equals("100000000003")) {
                    // 450 DT déjà remboursés cette année : plafond atteint
                    feuilleRepository.save(new FeuilleSoins(null, "FS-DEMO", a[0], "CNAM-REMBOURSEMENT",
                            StatutFeuille.VALIDEE, 900, 450, new Date(), "demo", null));
                }
            }
        }
    }

    private static Date date(String iso) {
        return Date.from(LocalDate.parse(iso).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
