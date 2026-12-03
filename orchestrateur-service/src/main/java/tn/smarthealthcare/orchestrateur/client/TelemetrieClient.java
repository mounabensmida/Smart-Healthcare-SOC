package tn.smarthealthcare.orchestrateur.client;

import io.grpc.ConnectivityState;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.orchestrateur.service.AlerteRecue;
import tn.smarthealthcare.orchestrateur.service.ConstantesRelais;
import tn.smarthealthcare.orchestrateur.service.PriseEnChargeService;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;
import tn.smarthealthcare.telemetrie.stub.TelemetrieServiceGrpc;

import java.util.Timer;
import java.util.TimerTask;

/**
 * Étape ① : l'orchestrateur s'abonne au service gRPC comme une centrale de surveillance
 * (streaming serveur, comme CentraleSurveillance) :
 * - SuivreAlertes : chaque alerte reçue lance le workflow de prise en charge ;
 * - SuivreMesures : chaque mesure des capteurs est relayée vers le tableau de bord (constantes en direct).
 * Si le service gRPC n'est pas (encore) démarré, nouvel essai toutes les 5 secondes.
 */
@Component
public class TelemetrieClient {

    private final PriseEnChargeService priseEnChargeService;
    private final ConstantesRelais constantesRelais;
    private final String host;
    private final int port;
    private final Timer timer = new Timer(true);
    private volatile ManagedChannel canalAlertes;

    public TelemetrieClient(PriseEnChargeService priseEnChargeService, ConstantesRelais constantesRelais,
                            @Value("${telemetrie.grpc.host}") String host,
                            @Value("${telemetrie.grpc.port}") int port) {
        this.priseEnChargeService = priseEnChargeService;
        this.constantesRelais = constantesRelais;
        this.host = host;
        this.port = port;
    }

    public void ecouter() {
        ecouterAlertes();
        ecouterMesures();
    }

    private void ecouterAlertes() {
        ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
        canalAlertes = channel;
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
                System.out.println("Service gRPC injoignable (alertes), nouvel essai dans 5 s");
                channel.shutdownNow();
                plusTard(TelemetrieClient.this::ecouterAlertes);
            }

            @Override
            public void onCompleted() {
                channel.shutdown();
                plusTard(TelemetrieClient.this::ecouterAlertes);
            }
        });
        System.out.println("Orchestrateur abonné aux alertes gRPC (" + host + ":" + port + ")");
    }

    private void ecouterMesures() {
        ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
        TelemetrieServiceGrpc.TelemetrieServiceStub asyncStub = TelemetrieServiceGrpc.newStub(channel);
        Telemetrie.SuiviRequest requete = Telemetrie.SuiviRequest.newBuilder().setCentrale("orchestrateur").build();

        asyncStub.suivreMesures(requete, new StreamObserver<>() {
            @Override
            public void onNext(Telemetrie.Mesure mesure) {
                constantesRelais.ajouter(mesure);
            }

            @Override
            public void onError(Throwable throwable) {
                channel.shutdownNow();
                plusTard(TelemetrieClient.this::ecouterMesures);
            }

            @Override
            public void onCompleted() {
                channel.shutdown();
                plusTard(TelemetrieClient.this::ecouterMesures);
            }
        });
    }

    /** true si la connexion gRPC est établie (écran d'exploitation de l'administrateur). */
    public boolean connecte() {
        ManagedChannel canal = canalAlertes;
        return canal != null && canal.getState(false) == ConnectivityState.READY;
    }

    private void plusTard(Runnable action) {
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                action.run();
            }
        }, 5000);
    }
}
