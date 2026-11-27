# Image d'exécution : Java 17 + le jar du service.
# Le jar est compilé avant sur le PC avec : mvn package -DskipTests (depuis la racine du projet)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/grpc-telemetrie-service-1.0.0.jar app.jar
EXPOSE 9090
ENTRYPOINT ["java", "-jar", "app.jar"]
