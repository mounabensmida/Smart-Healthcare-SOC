package tn.smarthealthcare.telemetrie;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealthcare.telemetrie.service.TelemetrieGrpcService;

@SpringBootApplication
public class TelemetrieApplication {

    public static void main(String[] args) {
        SpringApplication.run(TelemetrieApplication.class, args);
    }

    /** Déploie le web service sur un serveur gRPC (comme la classe GrpcServer du cours). */
    @Bean
    CommandLineRunner start(@Value("${grpc.port}") int port) {
        return args -> {
            // créer le serveur gRPC et y déployer le web service
            Server serveur = ServerBuilder.forPort(port)
                    .addService(new TelemetrieGrpcService())
                    .build();
            // démarrer le serveur
            serveur.start();
            System.out.println("Serveur gRPC démarré sur le port " + port + "...");
            Runtime.getRuntime().addShutdownHook(new Thread(serveur::shutdown));
        };
    }
}
