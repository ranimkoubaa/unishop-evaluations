FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY target/commande-service.jar app.jar

EXPOSE 8086

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
