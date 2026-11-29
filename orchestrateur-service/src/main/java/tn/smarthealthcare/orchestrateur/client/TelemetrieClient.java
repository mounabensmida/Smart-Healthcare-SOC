package tn.smarthealthcare.orchestrateur.client;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.orchestrateur.service.AlerteRecue;
import tn.smarthealthcare.orchestrateur.service.PriseEnChargeService;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;
import tn.smarthealthcare.telemetrie.stub.TelemetrieServiceGrpc;

import java.util.Timer;
import java.util.TimerTask;

/**
 * Étape ① : l'orchestrateur s'abonne aux alertes comme une centrale de surveillance
 * (streaming serveur SuivreAlertes, comme CentraleSurveillance). Chaque alerte reçue lance le workflow.
 * Si le service gRPC n'est pas (encore) démarré, nouvel essai toutes les 5 secondes.
 */
@Component
public class TelemetrieClient {

    private final PriseEnChargeService priseEnChargeService;
    private final String host;
    private final int port;
    private final Timer timer = new Timer(true);

    public TelemetrieClient(PriseEnChargeService priseEnChargeService,
                            @Value("${telemetrie.grpc.host}") String host,
                            @Value("${telemetrie.grpc.port}") int port) {
        this.priseEnChargeService = priseEnChargeService;
        this.host = host;
        this.port = port;
    }

    public void ecouter() {
        ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        TelemetrieServiceGrpc.TelemetrieServiceStub asyncStub = TelemetrieServiceGrpc.newStub(channel);
        Telemetrie.SuiviRequest requete = Telemetrie.SuiviRequest.newBuilder().setCentrale("orchestrateur").build();

        asyncStub.suivreAlertes(requete, new StreamObserver<>() {
            @Override
            public void onNext(Telemetrie.Alerte alerte) {
                priseEnChargeService.traiter(new AlerteRecue(alerte.getIdentifiantPatient(),
                        alerte.getType().name(), alerte.getNiveau().name(), alerte.getMessage()));
            }

            @Override
            public void onError(Throwable throwable) {
                System.out.println("Service gRPC injoignable, nouvel essai dans 5 s");
                channel.shutdownNow();
                reconnecter();
            }

            @Override
            public void onCompleted() {
                channel.shutdown();
                reconnecter();
            }
        });
        System.out.println("Orchestrateur abonné aux alertes gRPC (" + host + ":" + port + ")");
    }

    private void reconnecter() {
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                ecouter();
            }
        }, 5000);
    }
}
