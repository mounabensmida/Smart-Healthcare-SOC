FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/extension-demo-service-1.0.0.jar app.jar
EXPOSE 8095
ENTRYPOINT ["java", "-jar", "app.jar"]
