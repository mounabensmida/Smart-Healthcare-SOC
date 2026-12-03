package tn.smarthealthcare.portail;

import tn.smarthealthcare.portail.entities.Disponibilite;
import tn.smarthealthcare.portail.entities.Medecin;
import tn.smarthealthcare.portail.entities.Ordonnance;
import tn.smarthealthcare.portail.entities.Patient;
import tn.smarthealthcare.portail.repositories.DisponibiliteRepository;
import tn.smarthealthcare.portail.repositories.MedecinRepository;
import tn.smarthealthcare.portail.repositories.OrdonnanceRepository;
import tn.smarthealthcare.portail.repositories.PatientRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Données de démonstration FICTIVES : 20 patients et 3 médecins (personnes inventées).
 * Les comptes correspondent à auth-service, les identifiants patients aux services SOAP et GraphQL.
 * Au démarrage, chaque élément manquant est ajouté : base neuve ou base existante (Docker).
 */
public class DonneesDemo {

    // compte, nom, spécialité, lettre-clé de la consultation
    static final String[][] MEDECINS = {
            {"medecin01", "Dr Leila Ben Salah", "Médecine générale", "C"},
            {"medecin02", "Dr Karim Trabelsi", "Cardiologie", "CS"},
            {"medecin03", "Dr Sonia Gharbi", "Pneumologie", "CS"}
    };

    // compte, identifiant patient, matricule CNAM, nom, prénom, e-mail, téléphone, adresse, médecin traitant, ordonnance
    static final String[][] PATIENTS = {
            {"patient01", "100000000001", "12345678/42", "Ben Salem", "Hédi", "hedi.bensalem@mail.test", "+216 98 412 305", "18 rue d'Angleterre, 1000 Tunis", "medecin02", "Amlodipine 5 mg : 1 comprimé le matin ; Ramipril 5 mg : 1 comprimé le soir ; Acide acétylsalicylique 100 mg : 1 sachet par jour ; Atorvastatine 40 mg : 1 comprimé le soir"},
            {"patient02", "100000000002", "23456789/17", "Mejri", "Saïda", "saida.mejri@mail.test", "+216 55 203 118", "7 rue Habib Maazoun, 3000 Sfax", "medecin03", "Tiotropium 18 µg : 1 inhalation le matin ; Salbutamol 100 µg : 2 bouffées si gêne respiratoire"},
            {"patient03", "100000000003", "34567890/05", "Chaabane", "Mongi", "mongi.chaabane@mail.test", "+216 98 117 562", "24 avenue Léopold Senghor, 4000 Sousse", "medecin02", "Furosémide 40 mg : 1 comprimé le matin ; Bisoprolol 2,5 mg : 1 comprimé par jour ; Sacubitril/valsartan 49/51 mg : 1 comprimé matin et soir"},
            {"patient04", "100000000004", "45678901/33", "Jlassi", "Rim", "rim.jlassi@mail.test", "+216 50 664 271", "11 rue Ibn Al Jazzar, 3100 Kairouan", "medecin01", "Insuline glargine 100 UI/ml : 22 UI le soir ; Insuline asparte 100 UI/ml : selon la glycémie, avant les repas"},
            {"patient05", "100000000005", "56789012/61", "Dridi", "Moncef", "moncef.dridi@mail.test", "+216 98 560 829", "5 rue de Belgique, 7000 Bizerte", "medecin02", "Apixaban 5 mg : 1 comprimé matin et soir ; Bisoprolol 5 mg : 1 comprimé le matin"},
            {"patient06", "100000000006", "67890123/08", "Ayari", "Najet", "najet.ayari@mail.test", "+216 22 381 640", "32 avenue Habib Bourguiba, 2080 Ariana", "medecin01", "Metformine 850 mg : 1 comprimé matin et soir ; Gliclazide 60 mg : 1 comprimé le matin"},
            {"patient07", "100000000007", "78901234/27", "Karoui", "Habib", "habib.karoui@mail.test", "+216 97 204 318", "9 rue de l'Indépendance, 5000 Monastir", "medecin02", "Acide acétylsalicylique 100 mg : 1 sachet par jour ; Atorvastatine 80 mg : 1 comprimé le soir ; Bisoprolol 5 mg : 1 comprimé le matin"},
            {"patient08", "100000000008", "89012345/14", "Bouzid", "Sonia", "sonia.bouzid@mail.test", "+216 52 918 437", "14 rue Farhat Hached, 8000 Nabeul", "medecin03", "Budésonide/formotérol 200/6 µg : 1 inhalation matin et soir ; Salbutamol 100 µg : 2 bouffées si gêne respiratoire"},
            {"patient09", "100000000009", "90123456/39", "Hamdi", "Lotfi", "lotfi.hamdi@mail.test", "+216 98 335 702", "3 avenue Farhat Hached, 6000 Gabès", "medecin03", "Tiotropium 18 µg : 1 inhalation le matin ; Oxygénothérapie : 2 L/min la nuit ; Salbutamol 100 µg : 2 bouffées si gêne respiratoire"},
            {"patient10", "100000000010", "01234567/52", "Sassi", "Amel", "amel.sassi@mail.test", "+216 55 742 160", "21 rue des Jasmins, 2013 Ben Arous", "medecin02", "Amlodipine 10 mg : 1 comprimé le matin ; Indapamide 1,5 mg : 1 comprimé le matin"},
            {"patient11", "100000000011", "11223344/07", "Baccouche", "Kamel", "kamel.baccouche@mail.test", "+216 97 618 053", "6 rue du Port, 5100 Mahdia", "medecin02", "Furosémide 40 mg : 2 comprimés le matin ; Spironolactone 25 mg : 1 comprimé par jour ; Bisoprolol 2,5 mg : 1 comprimé par jour"},
            {"patient12", "100000000012", "22334455/45", "Mansouri", "Hayet", "hayet.mansouri@mail.test", "+216 50 427 386", "12 rue de Tunis, 9000 Béja", "medecin01", "Metformine 1000 mg : 1 comprimé matin et soir ; Périndopril 5 mg : 1 comprimé le matin"},
            {"patient13", "100000000013", "33445566/18", "Ferchichi", "Ridha", "ridha.ferchichi@mail.test", "+216 98 846 219", "8 avenue de la République, 4100 Médenine", "medecin01", "Metformine 850 mg : 1 comprimé matin et soir ; Sitagliptine 100 mg : 1 comprimé par jour"},
            {"patient14", "100000000014", "44556677/36", "Toumi", "Mounira", "mounira.toumi@mail.test", "+216 52 109 663", "17 rue Ibn Khaldoun, 2010 La Manouba", "medecin03", "Oxygénothérapie : 2 L/min en continu ; Pirfénidone 267 mg : 3 gélules 3 fois par jour"},
            {"patient15", "100000000015", "55667788/02", "Jendoubi", "Walid", "walid.jendoubi@mail.test", "+216 29 551 847", "4 rue Ali Belhouane, 8100 Jendouba", "medecin01", "Salbutamol 100 µg : 2 bouffées 15 min avant l'effort"},
            {"patient16", "100000000016", "66778899/44", "Laabidi", "Samira", "samira.laabidi@mail.test", "+216 55 318 902", "10 rue de la Liberté, 1200 Kasserine", "medecin02", "Furosémide 20 mg : 1 comprimé le matin ; Acénocoumarol 4 mg : dose adaptée selon l'INR"},
            {"patient17", "100000000017", "77889900/29", "Rekik", "Fethi", "fethi.rekik@mail.test", "+216 98 702 641", "26 route de Tunis, 3027 Sfax", "medecin02", "Rivaroxaban 20 mg : 1 comprimé le soir au repas ; Flécaïnide 100 mg : 1 comprimé matin et soir"},
            {"patient18", "100000000018", "88990011/13", "Haddad", "Ines", "ines.haddad@mail.test", "+216 22 615 390", "40 rue de Marseille, 1001 Tunis", "medecin01", "Salbutamol 100 µg : 2 bouffées si gêne respiratoire"},
            {"patient19", "100000000019", "99001122/50", "Guesmi", "Abdelaziz", "abdelaziz.guesmi@mail.test", "+216 97 803 126", "2 rue Abou El Kacem Chebbi, 2100 Gafsa", "medecin02", "Amlodipine 5 mg : 1 comprimé le matin ; Furosémide 40 mg : 1 comprimé le matin ; Allopurinol 100 mg : 1 comprimé par jour"},
            {"patient20", "100000000020", "10203040/31", "Zouari", "Leila", "leila.zouari@mail.test", "+216 55 920 418", "15 rue Ibn Sina, 4051 Sousse", "medecin01", "Metformine 850 mg : 1 comprimé matin et soir ; Lévothyroxine 75 µg : 1 comprimé le matin à jeun"}
    };

    static void charger(PatientRepository patientRepository, MedecinRepository medecinRepository,
                        DisponibiliteRepository disponibiliteRepository, OrdonnanceRepository ordonnanceRepository) {
        for (String[] m : MEDECINS) {
            if (medecinRepository.findByCompte(m[0]).isEmpty()) {
                Medecin medecin = medecinRepository.save(new Medecin(null, m[0], m[1], m[2], m[3], 1));
                for (DayOfWeek jour : joursDeConsultation(medecin.getSpecialite())) {
                    boolean matin = medecin.getSpecialite().equals("Médecine générale");
                    disponibiliteRepository.save(new Disponibilite(null, medecin.getId(), jour,
                            matin ? LocalTime.of(9, 0) : LocalTime.of(14, 0), matin ? LocalTime.of(12, 0) : LocalTime.of(17, 0), 30));
                }
            }
        }
        for (String[] p : PATIENTS) {
            if (patientRepository.findByCompte(p[0]).isEmpty()) {
                Patient patient = patientRepository.save(new Patient(null, p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7]));
                Medecin traitant = medecinRepository.findByCompte(p[8]).orElseThrow();
                ordonnanceRepository.save(new Ordonnance(null, patient.getId(), traitant.getId(), LocalDate.now().minusDays(21),
                        p[9], "Traitement de fond, renouvelable 3 mois. Ne pas interrompre sans avis médical."));
            }
        }
    }

    private static List<DayOfWeek> joursDeConsultation(String specialite) {
        return switch (specialite) {
            case "Cardiologie" -> List.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY);
            case "Pneumologie" -> List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);
            default -> List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        };
    }
}
