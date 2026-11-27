package tn.smarthealthcare.telemetrie.client;

import com.google.protobuf.Timestamp;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;
import tn.smarthealthcare.telemetrie.stub.TelemetrieServiceGrpc;

import java.io.IOException;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Capteur IoT virtuel (simple script, comme banqueclientgrpc5 du cours) :
 * envoie une mesure par seconde en streaming bidirectionnel et affiche la réponse du serveur.
 * Toutes les 4 mesures, il simule une valeur critique.
 *
 * Lancer : clic droit > Run As > Java Application (le serveur gRPC doit être démarré).
 */
public class CapteurVirtuel {

    public static void main(String[] args) throws IOException {
        String patient = args.length > 0 ? args[0] : "100000000001";

        // créer le canal de communication et le stub asynchrone
        ManagedChannel channel = ManagedChannelBuilder.forAddress("localhost", 9090)
                .usePlaintext()
                .build();
        TelemetrieServiceGrpc.TelemetrieServiceStub asyncStub = TelemetrieServiceGrpc.newStub(channel);

        // écouter les réponses du serveur
        StreamObserver<Telemetrie.Mesure> surveiller = asyncStub.surveiller(new StreamObserver<>() {
            @Override
            public void onNext(Telemetrie.Alerte alerte) {
                System.out.println("<-- " + alerte.getNiveau() + " " + alerte.getType() + " : " + alerte.getMessage());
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

        // envoyer une mesure chaque seconde, 12 fois
        Timer timer = new Timer();
        timer.schedule(new TimerTask() {
            int counter = 0;

            @Override
            public void run() {
                Telemetrie.Mesure mesure = genererMesure(patient, counter);
                surveiller.onNext(mesure);
                System.out.println("--> mesure " + counter + " : FC=" + mesure.getFrequenceCardiaque()
                        + " SpO2=" + mesure.getSaturationO2() + " T=" + mesure.getTemperature());
                counter++;
                if (counter == 12) {
                    surveiller.onCompleted();   // fin du flux
                    timer.cancel();
                }
            }
        }, 1000, 1000);

        System.out.println("Capteur démarré pour le patient " + patient + "...");
        System.in.read();
    }

    /** Valeurs fictives : normales, sauf une mesure sur quatre (crise cardiaque, détresse, chute). */
    static Telemetrie.Mesure genererMesure(String patient, int i) {
        int frequence = 70 + (int) (Math.random() * 15);
        int saturation = 96 + (int) (Math.random() * 3);
        boolean chute = false;
        if (i % 4 == 3) {
            switch (i / 4) {
                case 0 -> frequence = 135;   // crise cardiaque
                case 1 -> saturation = 86;   // détresse respiratoire
                default -> chute = true;     // chute
            }
        }
        long secondes = System.currentTimeMillis() / 1000;
        return Telemetrie.Mesure.newBuilder()
                .setIdentifiantPatient(patient)
                .setCapteurId("CAPTEUR-CARDIO-01")
                .setFrequenceCardiaque(frequence)
                .setSaturationO2(saturation)
                .setTemperature(36.5 + Math.round(Math.random() * 10) / 10.0)
                .setChute(chute)
                .setHorodatage(Timestamp.newBuilder().setSeconds(secondes).build())
                .build();
    }
}
