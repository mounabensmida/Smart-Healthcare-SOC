package tn.smarthealthcare.telemetrie;

import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.smarthealthcare.telemetrie.service.TelemetrieGrpcService;
import tn.smarthealthcare.telemetrie.stub.Telemetrie;
import tn.smarthealthcare.telemetrie.stub.TelemetrieServiceGrpc;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests des 4 modèles de communication avec un serveur gRPC en mémoire (sans réseau).
 */
class TelemetrieTest {

    Server serveur;
    ManagedChannel channel;

    @BeforeEach
    void demarrer() throws Exception {
        serveur = InProcessServerBuilder.forName("test").directExecutor()
                .addService(new TelemetrieGrpcService()).build().start();
        channel = InProcessChannelBuilder.forName("test").directExecutor().build();
    }

    @AfterEach
    void arreter() {
        channel.shutdownNow();
        serveur.shutdownNow();
    }

    static Telemetrie.Mesure mesure(int frequence, int saturation, double temperature, boolean chute) {
        return Telemetrie.Mesure.newBuilder().setIdentifiantPatient("100000000001")
                .setFrequenceCardiaque(frequence).setSaturationO2(saturation)
                .setTemperature(temperature).setChute(chute).build();
    }

    @Test
    void unaireLesSeuilsDeclenchentLaBonneAlerte() {
        TelemetrieServiceGrpc.TelemetrieServiceBlockingStub stub = TelemetrieServiceGrpc.newBlockingStub(channel);

        assertEquals(Telemetrie.NiveauAlerte.NORMAL, stub.analyserMesure(mesure(75, 97, 36.8, false)).getNiveau());
        assertEquals(Telemetrie.TypeAlerte.CRISE_CARDIAQUE, stub.analyserMesure(mesure(135, 97, 36.8, false)).getType());
        assertEquals(Telemetrie.TypeAlerte.DETRESSE_RESPIRATOIRE, stub.analyserMesure(mesure(75, 86, 36.8, false)).getType());
        assertEquals(Telemetrie.TypeAlerte.CHUTE, stub.analyserMesure(mesure(75, 97, 36.8, true)).getType());
        Telemetrie.Alerte fievre = stub.analyserMesure(mesure(75, 97, 39.5, false));
        assertEquals(Telemetrie.TypeAlerte.FIEVRE, fievre.getType());
        assertEquals(Telemetrie.NiveauAlerte.ATTENTION, fievre.getNiveau());
    }

    @Test
    void streamingClientRenvoieUnBilan() throws Exception {
        TelemetrieServiceGrpc.TelemetrieServiceStub stub = TelemetrieServiceGrpc.newStub(channel);
        CountDownLatch fin = new CountDownLatch(1);
        List<Telemetrie.Bilan> bilans = new CopyOnWriteArrayList<>();

        StreamObserver<Telemetrie.Mesure> lot = stub.envoyerLot(observateur(bilans, fin));
        lot.onNext(mesure(70, 97, 36.8, false));
        lot.onNext(mesure(80, 97, 36.8, false));
        lot.onNext(mesure(150, 97, 36.8, false));   // critique
        lot.onCompleted();

        assertTrue(fin.await(5, TimeUnit.SECONDS));
        Telemetrie.Bilan bilan = bilans.get(0);
        assertEquals(3, bilan.getNombreMesures());
        assertEquals(1, bilan.getNombreAlertes());
        assertEquals(100, bilan.getFrequenceMoyenne(), 0.001);
    }

    @Test
    void bidirectionnelEtCentraleAbonneeRecoitLesAlertes() throws Exception {
        TelemetrieServiceGrpc.TelemetrieServiceStub stub = TelemetrieServiceGrpc.newStub(channel);

        // la centrale s'abonne (streaming serveur)
        List<Telemetrie.Alerte> recuesParCentrale = new CopyOnWriteArrayList<>();
        stub.suivreAlertes(Telemetrie.SuiviRequest.newBuilder().setCentrale("test").build(),
                observateur(recuesParCentrale, new CountDownLatch(1)));

        // le capteur envoie 3 mesures (bidirectionnel)
        CountDownLatch fin = new CountDownLatch(1);
        List<Telemetrie.Alerte> reponses = new CopyOnWriteArrayList<>();
        StreamObserver<Telemetrie.Mesure> capteur = stub.surveiller(observateur(reponses, fin));
        capteur.onNext(mesure(72, 98, 36.7, false));
        capteur.onNext(mesure(75, 97, 36.8, true));    // chute
        capteur.onNext(mesure(30, 97, 36.8, false));   // crise cardiaque
        capteur.onCompleted();

        assertTrue(fin.await(5, TimeUnit.SECONDS));
        assertEquals(3, reponses.size());                       // une réponse par mesure
        assertEquals(2, recuesParCentrale.size());              // la centrale ne reçoit que les alertes
        assertEquals(Telemetrie.TypeAlerte.CHUTE, recuesParCentrale.get(0).getType());
    }

    @Test
    void lAbonneAuxMesuresRecoitToutesLesMesures() throws Exception {
        TelemetrieServiceGrpc.TelemetrieServiceStub stub = TelemetrieServiceGrpc.newStub(channel);
        List<Telemetrie.Mesure> mesuresRecues = new CopyOnWriteArrayList<>();
        stub.suivreMesures(Telemetrie.SuiviRequest.newBuilder().setCentrale("test").build(),
                observateur(mesuresRecues, new CountDownLatch(1)));

        CountDownLatch fin = new CountDownLatch(1);
        StreamObserver<Telemetrie.Mesure> capteur = stub.surveiller(observateur(new CopyOnWriteArrayList<>(), fin));
        capteur.onNext(mesure(72, 98, 36.7, false));   // normale
        capteur.onNext(mesure(140, 97, 36.8, false));  // critique
        capteur.onCompleted();

        assertTrue(fin.await(5, TimeUnit.SECONDS));
        assertEquals(2, mesuresRecues.size());          // normales ET critiques : constantes en direct
        assertEquals(140, mesuresRecues.get(1).getFrequenceCardiaque());
    }

    /** Observateur qui range les réponses dans une liste et signale la fin du flux. */
    static <T> StreamObserver<T> observateur(List<T> reponses, CountDownLatch fin) {
        return new StreamObserver<>() {
            @Override
            public void onNext(T value) {
                reponses.add(value);
            }

            @Override
            public void onError(Throwable throwable) {
                fin.countDown();
            }

            @Override
            public void onCompleted() {
                fin.countDown();
            }
        };
    }
}
