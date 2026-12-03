package tn.smarthealthcare.telemetrie.service;

import com.google.protobuf.Timestamp;
import io.grpc.stub.StreamObserver;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;
import tn.smarthealthcare.telemetrie.stub.TelemetrieServiceGrpc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Web service gRPC (comme « servicegrpc » du cours) : la classe hérite de la classe générée
 * à partir de telemetrie.proto et redéfinit les 4 opérations.
 */
public class TelemetrieGrpcService extends TelemetrieServiceGrpc.TelemetrieServiceImplBase {

    /** Centrales de surveillance abonnées (streaming serveur). */
    private final List<StreamObserver<Telemetrie.Alerte>> centrales = new CopyOnWriteArrayList<>();
    /** Abonnés au flux de toutes les mesures (l'orchestrateur, pour les constantes en direct). */
    private final List<StreamObserver<Telemetrie.Mesure>> abonnesMesures = new CopyOnWriteArrayList<>();

    // ------------------------------------------------------------------ 1. unaire

    @Override
    public void analyserMesure(Telemetrie.Mesure request, StreamObserver<Telemetrie.Alerte> responseObserver) {
        diffuserMesure(request);
        Telemetrie.Alerte alerte = analyser(request);
        diffuser(alerte);
        responseObserver.onNext(alerte);
        responseObserver.onCompleted();
    }

    // ------------------------------------------------------------------ 2. streaming serveur

    @Override
    public void suivreAlertes(Telemetrie.SuiviRequest request, StreamObserver<Telemetrie.Alerte> responseObserver) {
        // le flux reste ouvert : chaque nouvelle alerte sera envoyée par diffuser()
        centrales.add(responseObserver);
        System.out.println("Centrale abonnée : " + request.getCentrale());
    }

    // ------------------------------------------------------------------ 3. streaming client

    @Override
    public StreamObserver<Telemetrie.Mesure> envoyerLot(StreamObserver<Telemetrie.Bilan> responseObserver) {
        return new StreamObserver<>() {
            int nombre = 0;
            double sommeFrequence = 0;
            final List<Telemetrie.Alerte> alertes = new ArrayList<>();

            @Override
            public void onNext(Telemetrie.Mesure mesure) {
                nombre++;
                diffuserMesure(mesure);
                sommeFrequence += mesure.getFrequenceCardiaque();
                Telemetrie.Alerte alerte = analyser(mesure);
                if (alerte.getNiveau() != Telemetrie.NiveauAlerte.NORMAL) {
                    alertes.add(alerte);
                    diffuser(alerte);
                }
            }

            @Override
            public void onError(Throwable throwable) {
            }

            @Override
            public void onCompleted() {
                // le capteur a fini d'envoyer : on renvoie le bilan du lot
                Telemetrie.Bilan bilan = Telemetrie.Bilan.newBuilder()
                        .setNombreMesures(nombre)
                        .setNombreAlertes(alertes.size())
                        .setFrequenceMoyenne(nombre == 0 ? 0 : sommeFrequence / nombre)
                        .addAllAlertes(alertes)
                        .build();
                responseObserver.onNext(bilan);
                responseObserver.onCompleted();
            }
        };
    }

    // ------------------------------------------------------------------ 4. bidirectionnel

    @Override
    public StreamObserver<Telemetrie.Mesure> surveiller(StreamObserver<Telemetrie.Alerte> responseObserver) {
        return new StreamObserver<>() {
            @Override
            public void onNext(Telemetrie.Mesure mesure) {
                // une réponse immédiate pour chaque mesure reçue
                diffuserMesure(mesure);
                Telemetrie.Alerte alerte = analyser(mesure);
                diffuser(alerte);
                responseObserver.onNext(alerte);
            }

            @Override
            public void onError(Throwable throwable) {
            }

            @Override
            public void onCompleted() {
                responseObserver.onCompleted();
            }
        };
    }

    // ------------------------------------------------------------------ 5. streaming serveur (ajout)

    @Override
    public void suivreMesures(Telemetrie.SuiviRequest request, StreamObserver<Telemetrie.Mesure> responseObserver) {
        // comme suivreAlertes : le flux reste ouvert, chaque mesure reçue sera envoyée par diffuserMesure()
        abonnesMesures.add(responseObserver);
        System.out.println("Abonné aux mesures : " + request.getCentrale());
    }

    // ------------------------------------------------------------------ règles métier

    /**
     * Compare la mesure aux seuils critiques (valeurs fictives de démonstration).
     */
    public static Telemetrie.Alerte analyser(Telemetrie.Mesure m) {
        Telemetrie.TypeAlerte type = Telemetrie.TypeAlerte.AUCUNE;
        Telemetrie.NiveauAlerte niveau = Telemetrie.NiveauAlerte.NORMAL;
        String message = "Constantes normales";

        if (m.getChute()) {
            type = Telemetrie.TypeAlerte.CHUTE;
            niveau = Telemetrie.NiveauAlerte.CRITIQUE;
            message = "Chute détectée";
        } else if (m.getFrequenceCardiaque() > 120 || m.getFrequenceCardiaque() < 40) {
            type = Telemetrie.TypeAlerte.CRISE_CARDIAQUE;
            niveau = Telemetrie.NiveauAlerte.CRITIQUE;
            message = "Fréquence cardiaque " + m.getFrequenceCardiaque() + " bpm";
        } else if (m.getSaturationO2() < 90) {
            type = Telemetrie.TypeAlerte.DETRESSE_RESPIRATOIRE;
            niveau = Telemetrie.NiveauAlerte.CRITIQUE;
            message = "Saturation O2 " + m.getSaturationO2() + " %";
        } else if (m.getTemperature() > 39) {
            type = Telemetrie.TypeAlerte.FIEVRE;
            niveau = Telemetrie.NiveauAlerte.ATTENTION;
            message = "Température " + m.getTemperature() + " °C";
        }

        return Telemetrie.Alerte.newBuilder()
                .setIdentifiantPatient(m.getIdentifiantPatient())
                .setType(type)
                .setNiveau(niveau)
                .setMessage(message)
                .setHorodatage(maintenant())
                .build();
    }

    /** Envoie une alerte (sauf NORMAL) à toutes les centrales abonnées. */
    private void diffuser(Telemetrie.Alerte alerte) {
        if (alerte.getNiveau() == Telemetrie.NiveauAlerte.NORMAL) return;
        for (StreamObserver<Telemetrie.Alerte> centrale : centrales) {
            try {
                synchronized (centrale) {   // plusieurs capteurs peuvent écrire en même temps
                    centrale.onNext(alerte);
                }
            } catch (RuntimeException e) {
                centrales.remove(centrale);   // centrale déconnectée
            }
        }
    }

    /** Envoie chaque mesure reçue aux abonnés de SuivreMesures. */
    private void diffuserMesure(Telemetrie.Mesure mesure) {
        for (StreamObserver<Telemetrie.Mesure> abonne : abonnesMesures) {
            try {
                synchronized (abonne) {
                    abonne.onNext(mesure);
                }
            } catch (RuntimeException e) {
                abonnesMesures.remove(abonne);   // abonné déconnecté
            }
        }
    }

    private static Timestamp maintenant() {
        Instant now = Instant.now();
        return Timestamp.newBuilder().setSeconds(now.getEpochSecond()).setNanos(now.getNano()).build();
    }
}
