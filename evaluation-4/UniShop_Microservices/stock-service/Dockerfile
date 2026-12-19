FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY target/stock-service.jar app.jar

EXPOSE 8087

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
