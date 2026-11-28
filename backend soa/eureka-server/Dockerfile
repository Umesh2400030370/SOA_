FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S app && adduser -S app -G app

COPY target/eureka-server-0.0.1-SNAPSHOT.jar app.jar

USER app

ENV PORT=8761

EXPOSE 8761

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
