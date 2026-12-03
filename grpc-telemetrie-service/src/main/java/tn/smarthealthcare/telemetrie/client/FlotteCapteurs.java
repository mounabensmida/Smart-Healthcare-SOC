package tn.smarthealthcare.telemetrie.client;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;
import tn.smarthealthcare.telemetrie.stub.TelemetrieServiceGrpc;

import com.google.protobuf.Timestamp;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Flotte de capteurs IoT virtuels (données FICTIVES) : un capteur par patient suivi à domicile.
 * Chaque capteur ouvre un flux bidirectionnel Surveiller (comme CapteurVirtuel) et envoie une mesure
 * toutes les 5 secondes. Les constantes évoluent lentement autour des valeurs habituelles du patient ;
 * de temps en temps (en moyenne toutes les 4 minutes pour toute la flotte), un incident est simulé :
 * crise cardiaque, détresse respiratoire, chute ou fièvre.
 *
 * Lancement (conteneur « capteurs » du docker-compose, ou depuis le PC) :
 *   java -cp app.jar -Dloader.main=tn.smarthealthcare.telemetrie.client.FlotteCapteurs
 *        org.springframework.boot.loader.launch.PropertiesLauncher
 * Variables : CAPTEURS_HOST (localhost), CAPTEURS_PORT (9090), CAPTEURS_INCIDENT_SECONDES (240).
 */
public class FlotteCapteurs {

    // identifiant patient, service, niveau de risque, FC, SpO2 et température habituelles
    static final String[][] PATIENTS = {
            {"100000000001", "Cardiologie", "ELEVE", "78", "96", "36.8"},
            {"100000000002", "Pneumologie", "MOYEN", "84", "93", "36.9"},
            {"100000000003", "Cardiologie", "ELEVE", "82", "95", "36.7"},
            {"100000000004", "Endocrinologie", "FAIBLE", "74", "98", "36.6"},
            {"100000000005", "Cardiologie", "ELEVE", "88", "96", "36.8"},
            {"100000000006", "Endocrinologie", "MOYEN", "76", "97", "36.7"},
            {"100000000007", "Cardiologie", "ELEVE", "72", "96", "36.8"},
            {"100000000008", "Pneumologie", "MOYEN", "80", "97", "36.8"},
            {"100000000009", "Pneumologie", "ELEVE", "90", "93", "36.9"},
            {"100000000010", "Cardiologie", "MOYEN", "74", "98", "36.7"},
            {"100000000011", "Cardiologie", "ELEVE", "86", "94", "36.6"},
            {"100000000012", "Médecine générale", "MOYEN", "78", "97", "36.8"},
            {"100000000013", "Endocrinologie", "MOYEN", "80", "97", "36.7"},
            {"100000000014", "Pneumologie", "ELEVE", "92", "93", "36.8"},
            {"100000000015", "Médecine générale", "FAIBLE", "68", "98", "36.6"},
            {"100000000016", "Cardiologie", "MOYEN", "82", "97", "36.7"},
            {"100000000017", "Cardiologie", "ELEVE", "84", "96", "36.8"},
            {"100000000018", "Médecine générale", "FAIBLE", "72", "98", "36.7"},
            {"100000000019", "Cardiologie", "ELEVE", "76", "95", "36.6"},
            {"100000000020", "Endocrinologie", "MOYEN", "78", "97", "36.8"}
    };

    static final Random hasard = new Random();

    public static void main(String[] args) throws InterruptedException {
        String host = variable("CAPTEURS_HOST", "localhost");
        int port = Integer.parseInt(variable("CAPTEURS_PORT", "9090"));
        double intervalleIncident = Double.parseDouble(variable("CAPTEURS_INCIDENT_SECONDES", "240"));

        ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
        TelemetrieServiceGrpc.TelemetrieServiceStub asyncStub = TelemetrieServiceGrpc.newStub(channel);

        List<Capteur> capteurs = new ArrayList<>();
        for (String[] p : PATIENTS) {
            capteurs.add(new Capteur(asyncStub, p));
        }

        ScheduledExecutorService horloge = Executors.newScheduledThreadPool(2);
        for (int i = 0; i < capteurs.size(); i++) {
            // les capteurs sont décalés de 250 ms pour ne pas tous émettre au même instant
            horloge.scheduleAtFixedRate(capteurs.get(i)::mesurer, 250L * i, 5000, TimeUnit.MILLISECONDS);
        }
        // toutes les 5 s, un incident a une petite probabilité d'arriver chez un patient (plus souvent si risque élevé)
        horloge.scheduleAtFixedRate(() -> {
            if (hasard.nextDouble() < 5 / intervalleIncident) {
                choisir(capteurs).prevoirIncident();
            }
        }, 30, 5, TimeUnit.SECONDS);

        System.out.println("Flotte de " + capteurs.size() + " capteurs connectée à " + host + ":" + port);
        Thread.currentThread().join();   // tourne jusqu'à l'arrêt du conteneur
    }

    /** Tirage pondéré par le niveau de risque : ÉLEVÉ 3, MOYEN 2, FAIBLE 1. */
    static Capteur choisir(List<Capteur> capteurs) {
        int total = capteurs.stream().mapToInt(c -> c.poids).sum();
        int tirage = hasard.nextInt(total);
        for (Capteur c : capteurs) {
            tirage -= c.poids;
            if (tirage < 0) return c;
        }
        return capteurs.get(0);
    }

    static String variable(String nom, String defaut) {
        String valeur = System.getenv(nom);
        return valeur == null || valeur.isBlank() ? defaut : valeur;
    }

    /** Capteur d'un patient : garde ses constantes courantes et son flux gRPC. */
    static class Capteur {
        final TelemetrieServiceGrpc.TelemetrieServiceStub stub;
        final String patient;
        final String service;
        final int poids;
        final double fcHabituelle, spo2Habituelle, temperatureHabituelle;
        double fc, spo2, temperature;
        volatile String incident;                               // incident à simuler à la prochaine mesure
        volatile StreamObserver<Telemetrie.Mesure> flux;
        volatile long derniereReponse;                          // le serveur répond à chaque mesure

        Capteur(TelemetrieServiceGrpc.TelemetrieServiceStub stub, String[] p) {
            this.stub = stub;
            this.patient = p[0];
            this.service = p[1];
            this.poids = switch (p[2]) { case "ELEVE" -> 3; case "MOYEN" -> 2; default -> 1; };
            this.fcHabituelle = fc = Double.parseDouble(p[3]);
            this.spo2Habituelle = spo2 = Double.parseDouble(p[4]);
            this.temperatureHabituelle = temperature = Double.parseDouble(p[5]);
        }

        /** Le type d'incident dépend de la pathologie suivie. */
        void prevoirIncident() {
            double t = hasard.nextDouble();
            incident = switch (service) {
                case "Cardiologie" -> t < 0.7 ? "CRISE_CARDIAQUE" : "CHUTE";
                case "Pneumologie" -> t < 0.8 ? "DETRESSE_RESPIRATOIRE" : "CHUTE";
                default -> t < 0.5 ? "FIEVRE" : "CHUTE";
            };
            System.out.println("Incident simulé sur un capteur");   // aucune donnée médicale dans les logs
        }

        synchronized void mesurer() {
            try {
                if (flux != null && System.currentTimeMillis() - derniereReponse > 20_000) {
                    // plus de réponse depuis 20 s (service gRPC redémarré...) : on abandonne ce flux
                    StreamObserver<Telemetrie.Mesure> ancien = flux;
                    flux = null;
                    ancien.onError(new IllegalStateException("flux sans réponse"));
                }
                if (flux == null) {
                    ouvrir();
                }
                // évolution réaliste : retour progressif vers la valeur habituelle + petite variation
                fc += 0.2 * (fcHabituelle - fc) + hasard.nextGaussian() * 1.6;
                spo2 += 0.3 * (spo2Habituelle - spo2) + hasard.nextGaussian() * 0.4;
                temperature += 0.1 * (temperatureHabituelle - temperature) + hasard.nextGaussian() * 0.02;

                // hors incident, les valeurs restent dans les limites normales (aucune fausse alerte)
                int fcMesuree = Math.max(50, Math.min(115, (int) Math.round(fc)));
                int spo2Mesuree = Math.max(91, Math.min(99, (int) Math.round(spo2)));
                double temperatureMesuree = Math.min(38.4, Math.round(temperature * 10) / 10.0);
                boolean chute = false;

                String evenement = incident;
                incident = null;
                if (evenement != null) {
                    switch (evenement) {
                        case "CRISE_CARDIAQUE" -> { fcMesuree = 128 + hasard.nextInt(22); fc = 112; }   // pic, puis retour progressif
                        case "DETRESSE_RESPIRATOIRE" -> { spo2Mesuree = 84 + hasard.nextInt(5); spo2 = 90.5; }
                        case "FIEVRE" -> { temperatureMesuree = 39.2 + hasard.nextInt(6) / 10.0; temperature = 38.3; }
                        default -> { chute = true; fc += 15; }
                    }
                }

                flux.onNext(Telemetrie.Mesure.newBuilder()
                        .setIdentifiantPatient(patient)
                        .setCapteurId("CAPTEUR-" + patient.substring(patient.length() - 2))
                        .setFrequenceCardiaque(fcMesuree)
                        .setSaturationO2(spo2Mesuree)
                        .setTemperature(temperatureMesuree)
                        .setChute(chute)
                        .setHorodatage(Timestamp.newBuilder().setSeconds(System.currentTimeMillis() / 1000))
                        .build());
            } catch (RuntimeException e) {
                flux = null;   // serveur injoignable : nouvel essai à la prochaine mesure
            }
        }

        /** Ouvre le flux bidirectionnel ; les réponses du serveur (une par mesure) ne sont pas utilisées ici. */
        private void ouvrir() {
            derniereReponse = System.currentTimeMillis();
            List<StreamObserver<Telemetrie.Mesure>> courant = new ArrayList<>(1);
            courant.add(stub.surveiller(new StreamObserver<>() {
                @Override
                public void onNext(Telemetrie.Alerte alerte) {
                    derniereReponse = System.currentTimeMillis();
                }

                @Override
                public void onError(Throwable throwable) {
                    fermer(courant);
                }

                @Override
                public void onCompleted() {
                    fermer(courant);
                }
            }));
            flux = courant.get(0);
        }

        /** Flux terminé : on le rouvrira à la prochaine mesure (sauf si un nouveau flux l'a déjà remplacé). */
        private void fermer(List<StreamObserver<Telemetrie.Mesure>> courant) {
            if (!courant.isEmpty() && flux == courant.get(0)) {
                flux = null;
            }
        }
    }
}
