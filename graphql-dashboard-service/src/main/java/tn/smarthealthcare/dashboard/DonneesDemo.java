package tn.smarthealthcare.dashboard;

import tn.smarthealthcare.dashboard.entities.*;
import tn.smarthealthcare.dashboard.repositories.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Données de démonstration FICTIVES du tableau de bord : 20 patients (personnes inventées), leur profil,
 * leur traitement, leur historique de soins et la dernière heure de constantes. Les dates sont calculées
 * par rapport au jour du démarrage. Au démarrage, chaque patient (ou profil) manquant est ajouté.
 */
public class DonneesDemo {

    // identifiant, nom, prénom, service, pathologie, niveau de risque
    static final String[][] PATIENTS = {
            {"100000000001", "Ben Salem", "Hédi", "Cardiologie", "Hypertension artérielle", "ELEVE"},
            {"100000000002", "Mejri", "Saïda", "Pneumologie", "BPCO", "MOYEN"},
            {"100000000003", "Chaabane", "Mongi", "Cardiologie", "Insuffisance cardiaque", "ELEVE"},
            {"100000000004", "Jlassi", "Rim", "Endocrinologie", "Diabète de type 1", "FAIBLE"},
            {"100000000005", "Dridi", "Moncef", "Cardiologie", "Fibrillation atriale", "ELEVE"},
            {"100000000006", "Ayari", "Najet", "Endocrinologie", "Diabète de type 2", "MOYEN"},
            {"100000000007", "Karoui", "Habib", "Cardiologie", "Cardiopathie ischémique", "ELEVE"},
            {"100000000008", "Bouzid", "Sonia", "Pneumologie", "Asthme", "MOYEN"},
            {"100000000009", "Hamdi", "Lotfi", "Pneumologie", "BPCO", "ELEVE"},
            {"100000000010", "Sassi", "Amel", "Cardiologie", "Hypertension artérielle", "MOYEN"},
            {"100000000011", "Baccouche", "Kamel", "Cardiologie", "Insuffisance cardiaque", "ELEVE"},
            {"100000000012", "Mansouri", "Hayet", "Médecine générale", "Hypertension et diabète de type 2", "MOYEN"},
            {"100000000013", "Ferchichi", "Ridha", "Endocrinologie", "Diabète de type 2", "MOYEN"},
            {"100000000014", "Toumi", "Mounira", "Pneumologie", "Insuffisance respiratoire chronique", "ELEVE"},
            {"100000000015", "Jendoubi", "Walid", "Médecine générale", "Asthme", "FAIBLE"},
            {"100000000016", "Laabidi", "Samira", "Cardiologie", "Valvulopathie mitrale", "MOYEN"},
            {"100000000017", "Rekik", "Fethi", "Cardiologie", "Fibrillation atriale", "ELEVE"},
            {"100000000018", "Haddad", "Ines", "Médecine générale", "Asthme", "FAIBLE"},
            {"100000000019", "Guesmi", "Abdelaziz", "Cardiologie", "Hypertension et insuffisance rénale", "ELEVE"},
            {"100000000020", "Zouari", "Leila", "Endocrinologie", "Diabète de type 2", "MOYEN"}
    };

    // identifiant, naissance, sexe, groupe sanguin, allergies, antécédents, ville, adresse, téléphone, contact d'urgence, médecin traitant
    static final String[][] PROFILS = {
            {"100000000001", "1956-03-14", "M", "A+", "Pénicilline", "Infarctus du myocarde (2019) ; tabagisme sevré", "Tunis", "18 rue d'Angleterre, 1000 Tunis", "+216 98 412 305", "Mounira Ben Salem (épouse) +216 22 418 760", "Dr Karim Trabelsi"},
            {"100000000002", "1961-07-22", "F", "O+", "Aucune connue", "BPCO stade II ; ancienne fumeuse", "Sfax", "7 rue Habib Maazoun, 3000 Sfax", "+216 55 203 118", "Anis Mejri (fils) +216 97 330 214", "Dr Sonia Gharbi"},
            {"100000000003", "1948-11-05", "M", "B+", "Produits iodés", "Insuffisance cardiaque (FEVG 35 %) ; diabète de type 2", "Sousse", "24 avenue Léopold Senghor, 4000 Sousse", "+216 98 117 562", "Latifa Chaabane (épouse) +216 21 905 447", "Dr Karim Trabelsi"},
            {"100000000004", "1984-01-30", "F", "AB+", "Aucune connue", "Diabète de type 1 depuis 2002", "Kairouan", "11 rue Ibn Al Jazzar, 3100 Kairouan", "+216 50 664 271", "Sami Jlassi (frère) +216 29 774 015", "Dr Leila Ben Salah"},
            {"100000000005", "1953-04-09", "M", "O-", "Aspirine", "Fibrillation atriale permanente ; AVC ischémique (2021)", "Bizerte", "5 rue de Belgique, 7000 Bizerte", "+216 98 560 829", "Hela Dridi (fille) +216 24 116 903", "Dr Karim Trabelsi"},
            {"100000000006", "1966-09-17", "F", "A+", "Aucune connue", "Diabète de type 2 ; surpoids", "Ariana", "32 avenue Habib Bourguiba, 2080 Ariana", "+216 22 381 640", "Mohamed Ayari (époux) +216 98 723 056", "Dr Leila Ben Salah"},
            {"100000000007", "1950-12-02", "M", "A-", "Aucune connue", "Angioplastie coronaire (2020) ; hypercholestérolémie", "Monastir", "9 rue de l'Indépendance, 5000 Monastir", "+216 97 204 318", "Sonia Karoui (fille) +216 23 650 991", "Dr Karim Trabelsi"},
            {"100000000008", "1979-05-25", "F", "B+", "Pollens ; acariens", "Asthme allergique", "Nabeul", "14 rue Farhat Hached, 8000 Nabeul", "+216 52 918 437", "Walid Bouzid (époux) +216 92 471 380", "Dr Sonia Gharbi"},
            {"100000000009", "1959-08-11", "M", "O+", "Aucune connue", "BPCO stade III ; oxygénothérapie nocturne", "Gabès", "3 avenue Farhat Hached, 6000 Gabès", "+216 98 335 702", "Nadia Hamdi (épouse) +216 26 840 117", "Dr Sonia Gharbi"},
            {"100000000010", "1971-02-03", "F", "A+", "Sulfamides", "Hypertension artérielle depuis 2015", "Ben Arous", "21 rue des Jasmins, 2013 Ben Arous", "+216 55 742 160", "Khaled Sassi (frère) +216 98 213 774", "Dr Karim Trabelsi"},
            {"100000000011", "1945-06-28", "M", "O+", "Aucune connue", "Insuffisance cardiaque ; insuffisance rénale modérée", "Mahdia", "6 rue du Port, 5100 Mahdia", "+216 97 618 053", "Ines Baccouche (fille) +216 22 904 318", "Dr Karim Trabelsi"},
            {"100000000012", "1957-10-19", "F", "B-", "Aucune connue", "Hypertension artérielle ; diabète de type 2", "Béja", "12 rue de Tunis, 9000 Béja", "+216 50 427 386", "Riadh Mansouri (fils) +216 99 306 472", "Dr Leila Ben Salah"},
            {"100000000013", "1963-03-07", "M", "A+", "Aucune connue", "Diabète de type 2 ; rétinopathie débutante", "Médenine", "8 avenue de la République, 4100 Médenine", "+216 98 846 219", "Samia Ferchichi (épouse) +216 21 537 804", "Dr Leila Ben Salah"},
            {"100000000014", "1952-01-23", "F", "AB-", "Pénicilline", "Fibrose pulmonaire ; oxygénothérapie à domicile", "La Manouba", "17 rue Ibn Khaldoun, 2010 La Manouba", "+216 52 109 663", "Hatem Toumi (fils) +216 98 641 230", "Dr Sonia Gharbi"},
            {"100000000015", "1988-11-14", "M", "O+", "Aucune connue", "Asthme d'effort", "Jendouba", "4 rue Ali Belhouane, 8100 Jendouba", "+216 29 551 847", "Fatma Jendoubi (mère) +216 97 120 455", "Dr Leila Ben Salah"},
            {"100000000016", "1969-04-30", "F", "A+", "Aucune connue", "Rétrécissement mitral ; rhumatisme articulaire aigu dans l'enfance", "Kasserine", "10 rue de la Liberté, 1200 Kasserine", "+216 55 318 902", "Hichem Laabidi (époux) +216 98 905 236", "Dr Karim Trabelsi"},
            {"100000000017", "1955-09-08", "M", "B+", "Produits iodés", "Fibrillation atriale paroxystique ; hypertension artérielle", "Sfax", "26 route de Tunis, 3027 Sfax", "+216 98 702 641", "Olfa Rekik (épouse) +216 24 388 512", "Dr Karim Trabelsi"},
            {"100000000018", "1990-06-12", "F", "A+", "Arachides", "Asthme léger intermittent", "Tunis", "40 rue de Marseille, 1001 Tunis", "+216 22 615 390", "Yassine Haddad (frère) +216 98 457 201", "Dr Leila Ben Salah"},
            {"100000000019", "1943-12-27", "M", "O+", "Aucune connue", "Hypertension artérielle ancienne ; insuffisance rénale chronique stade 3", "Gafsa", "2 rue Abou El Kacem Chebbi, 2100 Gafsa", "+216 97 803 126", "Mourad Guesmi (fils) +216 98 260 734", "Dr Karim Trabelsi"},
            {"100000000020", "1965-08-04", "F", "B+", "Aucune connue", "Diabète de type 2 ; hypothyroïdie", "Sousse", "15 rue Ibn Sina, 4051 Sousse", "+216 55 920 418", "Nizar Zouari (époux) +216 98 174 625", "Dr Leila Ben Salah"}
    };

    // identifiant, médicament, posologie, en cours
    static final String[][] TRAITEMENTS = {
            {"100000000001", "Amlodipine 5 mg", "1 comprimé le matin", "true"},
            {"100000000001", "Ramipril 5 mg", "1 comprimé le soir", "true"},
            {"100000000001", "Acide acétylsalicylique 100 mg", "1 sachet par jour", "true"},
            {"100000000001", "Atorvastatine 40 mg", "1 comprimé le soir", "true"},
            {"100000000002", "Tiotropium 18 µg", "1 inhalation le matin", "true"},
            {"100000000002", "Salbutamol 100 µg", "2 bouffées si gêne respiratoire", "true"},
            {"100000000003", "Furosémide 40 mg", "1 comprimé le matin", "true"},
            {"100000000003", "Bisoprolol 2,5 mg", "1 comprimé par jour", "true"},
            {"100000000003", "Sacubitril/valsartan 49/51 mg", "1 comprimé matin et soir", "true"},
            {"100000000004", "Insuline glargine 100 UI/ml", "22 UI le soir", "true"},
            {"100000000004", "Insuline asparte 100 UI/ml", "selon la glycémie, avant les repas", "true"},
            {"100000000005", "Apixaban 5 mg", "1 comprimé matin et soir", "true"},
            {"100000000005", "Bisoprolol 5 mg", "1 comprimé le matin", "true"},
            {"100000000006", "Metformine 850 mg", "1 comprimé matin et soir", "true"},
            {"100000000006", "Gliclazide 60 mg", "1 comprimé le matin", "true"},
            {"100000000007", "Acide acétylsalicylique 100 mg", "1 sachet par jour", "true"},
            {"100000000007", "Atorvastatine 80 mg", "1 comprimé le soir", "true"},
            {"100000000007", "Bisoprolol 5 mg", "1 comprimé le matin", "true"},
            {"100000000008", "Budésonide/formotérol 200/6 µg", "1 inhalation matin et soir", "true"},
            {"100000000008", "Salbutamol 100 µg", "2 bouffées si gêne respiratoire", "true"},
            {"100000000009", "Tiotropium 18 µg", "1 inhalation le matin", "true"},
            {"100000000009", "Oxygénothérapie", "2 L/min la nuit", "true"},
            {"100000000009", "Salbutamol 100 µg", "2 bouffées si gêne respiratoire", "true"},
            {"100000000010", "Amlodipine 10 mg", "1 comprimé le matin", "true"},
            {"100000000010", "Indapamide 1,5 mg", "1 comprimé le matin", "true"},
            {"100000000011", "Furosémide 40 mg", "2 comprimés le matin", "true"},
            {"100000000011", "Spironolactone 25 mg", "1 comprimé par jour", "true"},
            {"100000000011", "Bisoprolol 2,5 mg", "1 comprimé par jour", "true"},
            {"100000000012", "Metformine 1000 mg", "1 comprimé matin et soir", "true"},
            {"100000000012", "Périndopril 5 mg", "1 comprimé le matin", "true"},
            {"100000000013", "Metformine 850 mg", "1 comprimé matin et soir", "true"},
            {"100000000013", "Sitagliptine 100 mg", "1 comprimé par jour", "true"},
            {"100000000014", "Oxygénothérapie", "2 L/min en continu", "true"},
            {"100000000014", "Pirfénidone 267 mg", "3 gélules 3 fois par jour", "true"},
            {"100000000015", "Salbutamol 100 µg", "2 bouffées 15 min avant l'effort", "true"},
            {"100000000016", "Furosémide 20 mg", "1 comprimé le matin", "true"},
            {"100000000016", "Acénocoumarol 4 mg", "dose adaptée selon l'INR", "true"},
            {"100000000017", "Rivaroxaban 20 mg", "1 comprimé le soir au repas", "true"},
            {"100000000017", "Flécaïnide 100 mg", "1 comprimé matin et soir", "true"},
            {"100000000018", "Salbutamol 100 µg", "2 bouffées si gêne respiratoire", "true"},
            {"100000000019", "Amlodipine 5 mg", "1 comprimé le matin", "true"},
            {"100000000019", "Furosémide 40 mg", "1 comprimé le matin", "true"},
            {"100000000019", "Allopurinol 100 mg", "1 comprimé par jour", "true"},
            {"100000000020", "Metformine 850 mg", "1 comprimé matin et soir", "true"},
            {"100000000020", "Lévothyroxine 75 µg", "1 comprimé le matin à jeun", "true"},
            {"100000000001", "Périndopril 4 mg", "arrêté (toux)", "false"}
    };

    // identifiant, fréquence cardiaque, saturation O2, température habituelles (pour la dernière heure de mesures)
    static final String[][] CONSTANTES = {
            {"100000000001", "78", "96", "36.8"},
            {"100000000002", "84", "93", "36.9"},
            {"100000000003", "82", "95", "36.7"},
            {"100000000004", "74", "98", "36.6"},
            {"100000000005", "88", "96", "36.8"},
            {"100000000006", "76", "97", "36.7"},
            {"100000000007", "72", "96", "36.8"},
            {"100000000008", "80", "97", "36.8"},
            {"100000000009", "90", "93", "36.9"},
            {"100000000010", "74", "98", "36.7"},
            {"100000000011", "86", "94", "36.6"},
            {"100000000012", "78", "97", "36.8"},
            {"100000000013", "80", "97", "36.7"},
            {"100000000014", "92", "93", "36.8"},
            {"100000000015", "68", "98", "36.6"},
            {"100000000016", "82", "97", "36.7"},
            {"100000000017", "84", "96", "36.8"},
            {"100000000018", "72", "98", "36.7"},
            {"100000000019", "76", "95", "36.6"},
            {"100000000020", "78", "97", "36.8"}
    };

    // identifiant, type, niveau, message, il y a combien de jours
    static final String[][] ALERTES = {
            {"100000000001", "CRISE_CARDIAQUE", "CRITIQUE", "Fréquence cardiaque 132 bpm", "2"},
            {"100000000002", "DETRESSE_RESPIRATOIRE", "CRITIQUE", "Saturation O2 87 %", "6"},
            {"100000000003", "FIEVRE", "ATTENTION", "Température 39,4 °C", "9"},
            {"100000000009", "DETRESSE_RESPIRATOIRE", "CRITIQUE", "Saturation O2 86 %", "4"},
            {"100000000017", "CRISE_CARDIAQUE", "CRITIQUE", "Fréquence cardiaque 146 bpm", "12"}
    };

    // historique des soins par service (type, description), du plus récent au plus ancien, un par mois
    static final Map<String, String[][]> SOINS = Map.ofEntries(
            Map.entry("Cardiologie", new String[][]{
                    {"Consultation", "Consultation de cardiologie : traitement reconduit"},
                    {"Examen", "ECG de repos : pas de modification récente"},
                    {"Biologie", "Ionogramme et créatinine : fonction rénale stable"},
                    {"Imagerie", "Échocardiographie : fonction ventriculaire évaluée"},
                    {"Examen", "Holter tensionnel 24 h : pression artérielle contrôlée"},
                    {"Biologie", "Bilan lipidique : LDL-cholestérol dans l'objectif"},
                    {"Consultation", "Consultation de cardiologie : adaptation des doses"},
                    {"Examen", "Épreuve d'effort : bonne tolérance"}}),
            Map.entry("Pneumologie", new String[][]{
                    {"Consultation", "Consultation de pneumologie : état respiratoire stable"},
                    {"Examen", "Spirométrie : trouble ventilatoire obstructif stable"},
                    {"Biologie", "Gazométrie artérielle : pas d'hypercapnie"},
                    {"Imagerie", "Radiographie thoracique : pas de foyer"},
                    {"Examen", "Test de marche de 6 minutes : 380 m"},
                    {"Examen", "Oxymétrie nocturne : désaturations modérées"},
                    {"Consultation", "Consultation de pneumologie : éducation thérapeutique"},
                    {"Biologie", "Numération formule sanguine : normale"}}),
            Map.entry("Endocrinologie", new String[][]{
                    {"Biologie", "HbA1c : 7,1 %"},
                    {"Consultation", "Consultation d'endocrinologie : objectifs glycémiques revus"},
                    {"Examen", "Fond d'œil : contrôle annuel"},
                    {"Biologie", "Microalbuminurie : négative"},
                    {"Consultation", "Examen des pieds : pas de lésion"},
                    {"Biologie", "Bilan lipidique : normal"},
                    {"Biologie", "HbA1c : 7,4 %"},
                    {"Consultation", "Consultation d'endocrinologie : ajustement du traitement"}}),
            Map.entry("Médecine générale", new String[][]{
                    {"Consultation", "Consultation de médecine générale : suivi"},
                    {"Biologie", "Bilan sanguin : glycémie et créatinine"},
                    {"Consultation", "Vaccination antigrippale saisonnière"},
                    {"Examen", "Mesure de la pression artérielle : 13/8"},
                    {"Consultation", "Consultation de médecine générale : renouvellement"},
                    {"Biologie", "Numération formule sanguine : normale"},
                    {"Examen", "ECG de repos : normal"},
                    {"Consultation", "Consultation de médecine générale : bilan annuel"}})
    );

    static void charger(PatientRepository patientRepository, ProfilPatientRepository profilRepository,
                        ConstanteVitaleRepository constanteRepository, AlerteRepository alerteRepository,
                        TraitementRepository traitementRepository, SoinRepository soinRepository) {
        LocalDateTime maintenant = LocalDateTime.now();
        for (String[] p : PATIENTS) {
            String id = p[0];
            if (patientRepository.existsById(id)) continue;
            patientRepository.save(new Patient(id, p[1], p[2], p[3], p[4], NiveauRisque.valueOf(p[5])));
            for (String[] t : TRAITEMENTS) {
                if (t[0].equals(id)) traitementRepository.save(new Traitement(null, id, t[1], t[2], Boolean.parseBoolean(t[3])));
            }
            String[][] soins = SOINS.get(p[3]);
            for (int i = 0; i < soins.length; i++) {
                soinRepository.save(new Soin(null, id, LocalDate.now().minusMonths(i + 1).minusDays(i * 3 % 11),
                        soins[i][0], soins[i][1]));
            }
            for (String[] a : ALERTES) {
                if (a[0].equals(id)) alerteRepository.save(new Alerte(null, id, TypeAlerte.valueOf(a[1]),
                        NiveauAlerte.valueOf(a[2]), a[3], maintenant.minusDays(Long.parseLong(a[4])).minusHours(3)));
            }
            for (String[] c : CONSTANTES) {
                if (!c[0].equals(id)) continue;
                for (int i = 0; i < 12; i++) {   // une mesure toutes les 5 minutes sur la dernière heure
                    constanteRepository.save(new ConstanteVitale(null, id, Integer.parseInt(c[1]) + (i * 7) % 5 - 2,
                            Integer.parseInt(c[2]) - (i % 3 == 0 ? 1 : 0), Double.parseDouble(c[3]) + (i % 3) / 10.0 - 0.1,
                            maintenant.minusMinutes(60 - i * 5)));
                }
            }
        }
        for (String[] f : PROFILS) {
            if (!profilRepository.existsById(f[0]) && patientRepository.existsById(f[0])) {
                profilRepository.save(new ProfilPatient(f[0], LocalDate.parse(f[1]), f[2], f[3], f[4], f[5], f[6], f[7],
                        f[8], f[9], f[10]));
            }
        }
    }
}
