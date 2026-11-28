FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S app && adduser -S app -G app

COPY target/incident-service-0.0.1-SNAPSHOT.jar app.jar

USER app

ENV PORT=8082

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
