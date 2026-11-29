package tn.smarthealthcare.orchestrateur.service;

import org.springframework.stereotype.Service;
import tn.smarthealthcare.orchestrateur.client.*;
import tn.smarthealthcare.orchestrateur.entities.PriseEnCharge;
import tn.smarthealthcare.orchestrateur.repositories.PriseEnChargeRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Workflow de prise en charge automatisée d'une alerte médicale à domicile (partie A) :
 * ① alerte reçue (gRPC) → ② droits d'assurance (SOAP) → ③ ambulance ou rendez-vous (REST)
 * → ④ fiche d'urgence sur le tableau de bord du médecin (GraphQL).
 *
 * Règle (fictive) : alerte CRITIQUE → ambulance ; alerte ATTENTION → rendez-vous d'urgence.
 * Une urgence vitale ne dépend pas des droits : l'ambulance part même si l'assurance refuse.
 * Si un service est en panne, l'étape est notée en erreur et le workflow continue.
 */
@Service
public class PriseEnChargeService {

    private final PriseEnChargeRepository repository;
    private final AuthClient authClient;
    private final DossierSoapClient dossierSoapClient;
    private final PortailRestClient portailRestClient;
    private final DashboardGraphqlClient dashboardGraphqlClient;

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
        // ① alerte reçue
        PriseEnCharge pec = new PriseEnCharge();
        pec.setIdentifiantPatient(alerte.identifiantPatient());
        pec.setTypeAlerte(alerte.type());
        pec.setNiveau(alerte.niveau());
        pec.setMessage(alerte.message());
        pec.setDateReception(LocalDateTime.now());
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

        // ② droits d'assurance (SOAP) ; le matricule est lu dans le portail REST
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

        // ③ action (REST)
        pec.setAction(ambulance ? "AMBULANCE" : "RENDEZ_VOUS");
        try {
            if (ambulance) {
                long id = portailRestClient.envoyerAmbulance(alerte.identifiantPatient(), alerte.type(), jeton);
                pec.setReference("AMBULANCE-" + id);
            } else {
                long id = portailRestClient.reserverRendezVous(alerte.identifiantPatient(), alerte.type(),
                        pec.getDroits(), pec.getMontantRembourse(), jeton);
                pec.setReference("RDV-" + id);
            }
        } catch (Exception e) {
            pec.setReference("ECHEC");
            erreurs.add("Action (REST) : " + e.getMessage());
        }

        // ④ fiche d'urgence (GraphQL)
        try {
            pec.setFicheId(dashboardGraphqlClient.creerFicheUrgence(fiche(pec), jeton));
        } catch (Exception e) {
            erreurs.add("Fiche (GraphQL) : " + e.getMessage());
        }

        pec.setEtat(erreurs.isEmpty() ? "TERMINEE" : "PARTIELLE");
        pec.setErreurs(String.join(" | ", erreurs));
        pec.setDateFin(LocalDateTime.now());
        // le log ne contient aucune donnée médicale : seulement le numéro, l'état et l'action
        System.out.println("Prise en charge n°" + pec.getId() + " : " + pec.getEtat() + " (" + pec.getReference() + ")");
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
        return fiche;
    }
}
