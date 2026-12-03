package tn.smarthealthcare.orchestrateur.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tn.smarthealthcare.orchestrateur.client.*;
import tn.smarthealthcare.orchestrateur.entities.PriseEnCharge;
import tn.smarthealthcare.orchestrateur.repositories.PriseEnChargeRepository;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Workflow de prise en charge automatisée d'une alerte médicale à domicile (partie A) :
 * ① alerte reçue (gRPC) → ② droits d'assurance (SOAP) → ③ ambulance ou rendez-vous (REST)
 * → ④ fiche d'urgence sur le tableau de bord du médecin (GraphQL).
 *
 * Règles (fictives) :
 * - alerte CRITIQUE → ambulance ; alerte ATTENTION → rendez-vous d'urgence ;
 * - une urgence vitale ne dépend pas des droits : l'ambulance part même si l'assurance refuse ;
 * - une seule intervention ouverte par patient : si une ambulance est déjà engagée (ou un rendez-vous
 *   d'urgence déjà programmé aujourd'hui), la nouvelle alerte lui est RATTACHEE, sans nouvelle action ;
 * - si un service est en panne, l'étape est notée en erreur et le workflow continue.
 */
@Service
public class PriseEnChargeService {

    public static final String AMBULANCE = "AMBULANCE";
    public static final String RENDEZ_VOUS = "RENDEZ_VOUS";
    public static final List<String> AMBULANCE_ACTIVE = List.of("ENVOYEE", "EN_ROUTE", "SUR_PLACE");
    private static final List<String> ETAPES = List.of("ENVOYEE", "EN_ROUTE", "SUR_PLACE", "CLOTUREE");

    private final PriseEnChargeRepository repository;
    private final AuthClient authClient;
    private final DossierSoapClient dossierSoapClient;
    private final PortailRestClient portailRestClient;
    private final DashboardGraphqlClient dashboardGraphqlClient;

    // durées simulées du trajet de l'ambulance (en secondes)
    @Value("${intervention.en-route:60}")
    private long enRoute;
    @Value("${intervention.sur-place:600}")
    private long surPlace;
    @Value("${intervention.cloture:2100}")
    private long cloture;

    public PriseEnChargeService(PriseEnChargeRepository repository, AuthClient authClient,
                                DossierSoapClient dossierSoapClient, PortailRestClient portailRestClient,
                                DashboardGraphqlClient dashboardGraphqlClient) {
        this.repository = repository;
        this.authClient = authClient;
        this.dossierSoapClient = dossierSoapClient;
        this.portailRestClient = portailRestClient;
        this.dashboardGraphqlClient = dashboardGraphqlClient;
    }

    public PriseEnCharge traiter(AlerteRecue alerte) {
        return traiter(alerte, LocalDateTime.now());
    }

    /**
     * Même workflow, pour une alerte arrivée à l'heure indiquée : utilisé par JourneeDemo pour rejouer
     * les alertes de la journée (ses dates sont celles du jour, jamais dans le futur).
     */
    public synchronized PriseEnCharge traiter(AlerteRecue alerte, LocalDateTime heure) {
        long debut = System.currentTimeMillis();
        // ① alerte reçue
        PriseEnCharge pec = new PriseEnCharge();
        pec.setIdentifiantPatient(alerte.identifiantPatient());
        pec.setTypeAlerte(alerte.type());
        pec.setNiveau(alerte.niveau());
        pec.setMessage(alerte.message());
        pec.setDateReception(heure);
        pec = repository.save(pec);
        System.out.println("Prise en charge n°" + pec.getId() + " : alerte reçue");

        List<String> erreurs = new ArrayList<>();
        boolean ambulance = "CRITIQUE".equals(alerte.niveau());
        String jeton = null;
        try {
            jeton = authClient.jeton();
        } catch (Exception e) {
            erreurs.add("Authentification : " + e.getMessage());
        }

        Optional<PriseEnCharge> enCours = interventionEnCours(alerte.identifiantPatient(), ambulance, heure);
        if (enCours.isPresent()) {
            // ②③ déjà faits pour l'intervention en cours : on reprend ses droits et sa référence
            PriseEnCharge principale = enCours.get();
            pec.setDroits(principale.getDroits());
            pec.setMotifsRefus(principale.getMotifsRefus());
            pec.setMontantRembourse(principale.getMontantRembourse());
            pec.setAction(principale.getAction());
            pec.setReference(principale.getReference());
            pec.setStatutIntervention("RATTACHEE");
            pec.setInterventionId(principale.getId());
        } else {
            verifierDroits(pec, alerte, ambulance, jeton, erreurs);
            declencherAction(pec, alerte, ambulance, jeton, erreurs);
        }

        // ④ fiche d'urgence (GraphQL) : l'alerte apparaît dans le dossier du patient
        try {
            pec.setFicheId(dashboardGraphqlClient.creerFicheUrgence(fiche(pec), jeton));
        } catch (Exception e) {
            erreurs.add("Fiche (GraphQL) : " + e.getMessage());
        }

        if (!erreurs.isEmpty()) {
            authClient.oublier();   // au cas où le jeton ne serait plus valide
        }
        pec.setEtat(erreurs.isEmpty() ? "TERMINEE" : "PARTIELLE");
        pec.setErreurs(String.join(" | ", erreurs));
        pec.setDateFin(heure.plusNanos((System.currentTimeMillis() - debut) * 1_000_000));   // durée réelle du workflow
        // le log ne contient aucune donnée médicale : seulement le numéro, l'état et l'action
        System.out.println("Prise en charge n°" + pec.getId() + " : " + pec.getEtat() + " (" + pec.getReference()
                + (pec.getInterventionId() != null ? ", rattachée au n°" + pec.getInterventionId() : "") + ")");
        return repository.save(pec);
    }

    /** ② droits d'assurance (SOAP) ; le matricule est lu dans le portail REST. */
    private void verifierDroits(PriseEnCharge pec, AlerteRecue alerte, boolean ambulance, String jeton, List<String> erreurs) {
        pec.setDroits("NON_VERIFIES");
        pec.setMotifsRefus("");
        try {
            String matricule = portailRestClient.matricule(alerte.identifiantPatient(), jeton);
            Droits droits = dossierSoapClient.verifierDroits(alerte.identifiantPatient(), matricule,
                    ambulance ? "V" : "C", authClient.compte());
            pec.setDroits(droits.statut());
            pec.setMotifsRefus(String.join(",", droits.motifs()));
            pec.setMontantRembourse(droits.montantRembourse());
        } catch (Exception e) {
            erreurs.add("Droits (SOAP) : " + e.getMessage());
        }
    }

    /** ③ action (REST) : ambulance ou rendez-vous d'urgence. */
    private void declencherAction(PriseEnCharge pec, AlerteRecue alerte, boolean ambulance, String jeton, List<String> erreurs) {
        pec.setAction(ambulance ? AMBULANCE : RENDEZ_VOUS);
        try {
            if (ambulance) {
                long id = portailRestClient.envoyerAmbulance(alerte.identifiantPatient(), alerte.type(), jeton);
                pec.setReference("AMBULANCE-" + id);
                pec.setStatutIntervention("ENVOYEE");
            } else {
                long id = portailRestClient.reserverRendezVous(alerte.identifiantPatient(), alerte.type(),
                        pec.getDroits(), pec.getMontantRembourse(), jeton);
                pec.setReference("RDV-" + id);
                pec.setStatutIntervention("PROGRAMME");
            }
        } catch (Exception e) {
            pec.setReference("ECHEC");
            pec.setStatutIntervention("ECHEC");   // pas d'intervention : la prochaine alerte réessaiera
            erreurs.add("Action (REST) : " + e.getMessage());
        }
    }

    /**
     * Intervention déjà ouverte pour ce patient :
     * une ambulance engagée couvre toute nouvelle alerte ; un rendez-vous d'urgence du jour couvre
     * une nouvelle alerte ATTENTION (une alerte CRITIQUE déclenche quand même une ambulance).
     */
    private Optional<PriseEnCharge> interventionEnCours(String patient, boolean critique, LocalDateTime heure) {
        Optional<PriseEnCharge> ambulance = repository
                .findFirstByIdentifiantPatientAndActionAndStatutInterventionInAndDateReceptionBetweenOrderByDateReceptionDesc(
                        patient, AMBULANCE, AMBULANCE_ACTIVE, heure.minusDays(1), heure);
        if (ambulance.isPresent() || critique) {
            return ambulance;
        }
        return repository
                .findFirstByIdentifiantPatientAndActionAndStatutInterventionInAndDateReceptionBetweenOrderByDateReceptionDesc(
                        patient, RENDEZ_VOUS, List.of("PROGRAMME"), heure.toLocalDate().atStartOfDay(), heure);
    }

    // ------------------------------------------------------------------ suivi des interventions

    /** Toutes les 15 s : l'ambulance avance (envoyée → en route → sur place → clôturée) selon des durées simulées. */
    @Scheduled(fixedDelay = 15000)
    public void avancerInterventions() {
        avancerInterventions(LocalDateTime.now());
    }

    /** Situation des ambulances à l'instant indiqué (maintenant, ou l'heure d'une alerte rejouée). */
    public synchronized void avancerInterventions(LocalDateTime maintenant) {
        for (PriseEnCharge pec : repository.findByStatutInterventionIn(AMBULANCE_ACTIVE)) {
            if (pec.getDateReception().isAfter(maintenant)) continue;
            long secondes = Duration.between(pec.getDateReception(), maintenant).getSeconds();
            String statut = secondes >= cloture ? "CLOTUREE"
                    : secondes >= surPlace ? "SUR_PLACE"
                    : secondes >= enRoute ? "EN_ROUTE" : "ENVOYEE";
            // le statut ne fait qu'avancer (ENVOYEE, EN_ROUTE, SUR_PLACE puis CLOTUREE)
            if (ETAPES.indexOf(statut) > ETAPES.indexOf(pec.getStatutIntervention())) {
                pec.setStatutIntervention(statut);
                if (statut.equals("CLOTUREE")) {
                    pec.setDateCloture(pec.getDateReception().plusSeconds(cloture));   // fin de la mission simulée
                }
                repository.save(pec);
            }
        }
    }

    /** Clôture manuelle par le médecin (patient pris en charge, ou fausse alerte). */
    public synchronized PriseEnCharge cloturer(Long id) {
        PriseEnCharge pec = repository.findById(id).orElseThrow(() -> new NoSuchElementException("Prise en charge introuvable"));
        if (!AMBULANCE_ACTIVE.contains(pec.getStatutIntervention()) && !"PROGRAMME".equals(pec.getStatutIntervention())) {
            throw new IllegalStateException("Cette intervention n'est pas en cours");
        }
        pec.setStatutIntervention("CLOTUREE");
        pec.setDateCloture(LocalDateTime.now());
        return repository.save(pec);
    }

    private Map<String, Object> fiche(PriseEnCharge pec) {
        Map<String, Object> fiche = new HashMap<>();
        fiche.put("patientId", pec.getIdentifiantPatient());
        fiche.put("type", pec.getTypeAlerte());
        fiche.put("niveau", pec.getNiveau());
        fiche.put("message", pec.getMessage());
        fiche.put("droits", pec.getDroits());
        fiche.put("motifsRefus", pec.getMotifsRefus().isEmpty() ? List.of() : List.of(pec.getMotifsRefus().split(",")));
        fiche.put("montantRembourse", pec.getMontantRembourse());
        fiche.put("action", pec.getAction());
        fiche.put("reference", pec.getReference());
        fiche.put("date", pec.getDateReception().toString());
        return fiche;
    }
}
