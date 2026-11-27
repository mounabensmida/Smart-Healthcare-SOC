package tn.smarthealthcare.telemetrie.client;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;
import tn.smarthealthcare.telemetrie.stub.TelemetrieServiceGrpc;

import java.io.IOException;

/**
 * Centrale de surveillance (streaming serveur, comme banqueclientgrpc3 du cours) :
 * s'abonne une fois et reçoit chaque alerte dès qu'un capteur la déclenche.
 *
 * Lancer d'abord la centrale, puis CapteurVirtuel.
 */
public class CentraleSurveillance {

    public static void main(String[] args) throws IOException {
        ManagedChannel channel = ManagedChannelBuilder.forAddress("localhost", 9090)
                .usePlaintext()
                .build();
        TelemetrieServiceGrpc.TelemetrieServiceStub asyncStub = TelemetrieServiceGrpc.newStub(channel);

        Telemetrie.SuiviRequest request = Telemetrie.SuiviRequest.newBuilder()
                .setCentrale("Centrale de surveillance - Cardiologie")
                .build();

        asyncStub.suivreAlertes(request, new StreamObserver<>() {
            @Override
            public void onNext(Telemetrie.Alerte alerte) {
                System.out.println("----------------------------");
                System.out.println("ALERTE " + alerte.getNiveau() + " : " + alerte.getType());
                System.out.println("Patient : " + alerte.getIdentifiantPatient());
                System.out.println(alerte.getMessage());
            }

            @Override
            public void onError(Throwable throwable) {
                System.out.println(throwable.getMessage());
            }

            @Override
            public void onCompleted() {
                System.out.println("Fin.");
            }
        });

        System.out.println("En attente des alertes...");
        System.in.read();
    }
}
