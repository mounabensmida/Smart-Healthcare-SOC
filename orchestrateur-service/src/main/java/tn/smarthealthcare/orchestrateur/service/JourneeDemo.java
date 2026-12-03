package tn.smarthealthcare.orchestrateur.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.orchestrateur.repositories.PriseEnChargeRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Journée de démonstration (données FICTIVES) : chaque jour, une dizaine d'alertes réparties entre 7 h et 22 h
 * sont rejouées dans le VRAI workflow (SOAP, REST puis GraphQL), avec l'heure où elles sont censées arriver.
 * Ainsi, quel que soit le jour où l'application est ouverte, chaque espace a des données datées du jour :
 * interventions et fiches d'urgence (médecin), supervision et journal (administrateur), rendez-vous d'urgence (patient).
 *
 * Le scénario dépend seulement de la date (même tirage au hasard pour un même jour) : après un redémarrage,
 * les alertes déjà rejouées sont reconnues et ne sont pas créées deux fois. Une alerte n'est rejouée qu'une fois
 * son heure passée : les nouvelles arrivent au fil de la journée, en plus des incidents simulés par les capteurs.
 */
@Component
public class JourneeDemo {

    // identifiant patient, service, niveau de risque (mêmes patients que la flotte de capteurs)
    static final String[][] PATIENTS = {
            {"100000000001", "Cardiologie", "ELEVE"}, {"100000000002", "Pneumologie", "MOYEN"},
            {"100000000003", "Cardiologie", "ELEVE"}, {"100000000004", "Endocrinologie", "FAIBLE"},
            {"100000000005", "Cardiologie", "ELEVE"}, {"100000000006", "Endocrinologie", "MOYEN"},
            {"100000000007", "Cardiologie", "ELEVE"}, {"100000000008", "Pneumologie", "MOYEN"},
            {"100000000009", "Pneumologie", "ELEVE"}, {"100000000010", "Cardiologie", "MOYEN"},
            {"100000000011", "Cardiologie", "ELEVE"}, {"100000000012", "Médecine générale", "MOYEN"},
            {"100000000013", "Endocrinologie", "MOYEN"}, {"100000000014", "Pneumologie", "ELEVE"},
            {"100000000015", "Médecine générale", "FAIBLE"}, {"100000000016", "Cardiologie", "MOYEN"},
            {"100000000017", "Cardiologie", "ELEVE"}, {"100000000018", "Médecine générale", "FAIBLE"},
            {"100000000019", "Cardiologie", "ELEVE"}, {"100000000020", "Endocrinologie", "MOYEN"}
    };

    /** Une alerte du scénario : heure d'arrivée et alerte telle que le service gRPC l'aurait envoyée. */
    public record Evenement(LocalDateTime heure, AlerteRecue alerte) {
    }

    private final PriseEnChargeService service;
    private final PriseEnChargeRepository repository;
    private final EtatServices etatServices;
    private final Set<LocalDateTime> rejouees = new HashSet<>();

    public JourneeDemo(PriseEnChargeService service, PriseEnChargeRepository repository, EtatServices etatServices) {
        this.service = service;
        this.repository = repository;
        this.etatServices = etatServices;
    }

    /** Scénario d'un jour : 8 à 10 alertes de patients différents (dont patient01), et des alertes « de suite ». */
    public static List<Evenement> scenario(LocalDate jour) {
        Random hasard = new Random(jour.toEpochDay());
        List<String[]> patients = new ArrayList<>(Arrays.asList(PATIENTS));
        List<Evenement> liste = new ArrayList<>();
        int nombre = 8 + hasard.nextInt(3);
        for (int i = 0; i < nombre; i++) {
            String[] p = tirer(patients, hasard);
            patients.remove(p);   // un patient différent pour chaque alerte principale
            LocalDateTime heure = jour.atTime(7, 0).plusMinutes(i * 900L / nombre + hasard.nextInt(900 / nombre))
                    .plusSeconds(hasard.nextInt(60));
            AlerteRecue alerte = alerte(p, hasard);
            liste.add(new Evenement(heure, alerte));
            if (i % 4 == 1 && alerte.niveau().equals("CRITIQUE")) {
                // le capteur détecte une 2e anomalie pendant l'intervention : elle sera rattachée à l'ambulance
                liste.add(new Evenement(heure.plusMinutes(4 + hasard.nextInt(6)),
                        new AlerteRecue(p[0], "CHUTE", "CRITIQUE", "Chute détectée")));
            }
        }
        if (patients.contains(PATIENTS[0])) {
            // Hédi Ben Salem (compte patient01, utilisé en démonstration) a toujours une alerte dans la matinée
            Random autre = new Random(jour.toEpochDay() + 1);
            liste.add(new Evenement(jour.atTime(9, 0).plusMinutes(autre.nextInt(120)).plusSeconds(autre.nextInt(60)),
                    alerte(PATIENTS[0], autre)));
        }
        liste.sort(Comparator.comparing(Evenement::heure));
        return liste;
    }

    /** Tirage pondéré par le niveau de risque : ÉLEVÉ 3, MOYEN 2, FAIBLE 1. */
    private static String[] tirer(List<String[]> patients, Random hasard) {
        int total = patients.stream().mapToInt(JourneeDemo::poids).sum();
        int tirage = hasard.nextInt(total);
        for (String[] p : patients) {
            tirage -= poids(p);
            if (tirage < 0) return p;
        }
        return patients.get(0);
    }

    private static int poids(String[] p) {
        return switch (p[2]) { case "ELEVE" -> 3; case "MOYEN" -> 2; default -> 1; };
    }

    /** Le type d'alerte dépend de la pathologie suivie ; les messages sont ceux du service gRPC. */
    private static AlerteRecue alerte(String[] p, Random hasard) {
        double t = hasard.nextDouble();
        String type = switch (p[1]) {
            case "Cardiologie" -> t < 0.75 ? "CRISE_CARDIAQUE" : "CHUTE";
            case "Pneumologie" -> t < 0.8 ? "DETRESSE_RESPIRATOIRE" : "CHUTE";
            default -> t < 0.7 ? "FIEVRE" : "CHUTE";
        };
        return switch (type) {
            case "CRISE_CARDIAQUE" -> new AlerteRecue(p[0], type, "CRITIQUE", "Fréquence cardiaque " + (128 + hasard.nextInt(25)) + " bpm");
            case "DETRESSE_RESPIRATOIRE" -> new AlerteRecue(p[0], type, "CRITIQUE", "Saturation O2 " + (83 + hasard.nextInt(6)) + " %");
            case "FIEVRE" -> new AlerteRecue(p[0], type, "ATTENTION", "Température " + (39.1 + hasard.nextInt(8) / 10.0) + " °C");
            default -> new AlerteRecue(p[0], type, "CRITIQUE", "Chute détectée");
        };
    }

    /** Toutes les minutes : rejoue les alertes du jour dont l'heure est passée (et pas encore rejouées). */
    @Scheduled(initialDelay = 30000, fixedDelay = 60000)
    public void rejouer() {
        rejouer(LocalDateTime.now());
    }

    public void rejouer(LocalDateTime maintenant) {
        for (Evenement e : scenario(maintenant.toLocalDate())) {
            if (e.heure().isAfter(maintenant)) break;              // pas encore arrivée
            if (rejouees.contains(e.heure())) continue;
            if (repository.existsByIdentifiantPatientAndDateReception(e.alerte().identifiantPatient(), e.heure())) {
                rejouees.add(e.heure());                           // déjà rejouée avant un redémarrage
                continue;
            }
            if (!servicesPrets()) return;                          // au démarrage : on attend que tout réponde
            service.avancerInterventions(e.heure());              // situation des ambulances à cette heure-là
            service.traiter(e.alerte(), e.heure());
            rejouees.add(e.heure());
        }
        service.avancerInterventions(maintenant);
    }

    private boolean servicesPrets() {
        Map<String, Boolean> etat = etatServices.verifier();
        return etat.getOrDefault("auth", false) && etat.getOrDefault("soap", false)
                && etat.getOrDefault("rest", false) && etat.getOrDefault("graphql", false);
    }
}
