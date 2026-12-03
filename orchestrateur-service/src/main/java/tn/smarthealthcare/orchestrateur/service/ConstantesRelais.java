package tn.smarthealthcare.orchestrateur.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.orchestrateur.client.AuthClient;
import tn.smarthealthcare.orchestrateur.client.DashboardGraphqlClient;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Relais des constantes vitales : les mesures reçues en continu par gRPC (SuivreMesures) sont
 * regroupées puis envoyées au tableau de bord en UNE mutation GraphQL toutes les 5 secondes
 * (un lot plutôt qu'un appel par mesure). Aucune donnée médicale n'est écrite dans les logs.
 */
@Component
public class ConstantesRelais {

    private final ConcurrentLinkedQueue<Telemetrie.Mesure> enAttente = new ConcurrentLinkedQueue<>();
    private final AuthClient authClient;
    private final DashboardGraphqlClient dashboardGraphqlClient;

    public ConstantesRelais(AuthClient authClient, DashboardGraphqlClient dashboardGraphqlClient) {
        this.authClient = authClient;
        this.dashboardGraphqlClient = dashboardGraphqlClient;
    }

    public void ajouter(Telemetrie.Mesure mesure) {
        enAttente.add(mesure);
    }

    @Scheduled(fixedDelay = 5000)
    public void envoyer() {
        List<Map<String, Object>> lot = new ArrayList<>();
        Telemetrie.Mesure m;
        while ((m = enAttente.poll()) != null && lot.size() < 500) {
            LocalDateTime date = LocalDateTime.ofInstant(Instant.ofEpochSecond(m.getHorodatage().getSeconds()),
                    ZoneId.systemDefault());
            lot.add(Map.of("patientId", m.getIdentifiantPatient(),
                    "frequenceCardiaque", m.getFrequenceCardiaque(),
                    "saturationO2", m.getSaturationO2(),
                    "temperature", m.getTemperature(),
                    "date", date.toString()));
        }
        if (lot.isEmpty()) return;
        try {
            dashboardGraphqlClient.enregistrerConstantes(lot, authClient.jeton());
        } catch (Exception e) {
            // tableau de bord indisponible : ce lot est perdu, le suivant sera envoyé dans 5 s
            authClient.oublier();
            System.out.println("Constantes non transmises (" + lot.size() + " mesures) : " + e.getClass().getSimpleName());
        }
    }
}
