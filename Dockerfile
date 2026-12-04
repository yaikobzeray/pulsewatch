
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN useradd --system --uid 1001 appuser

COPY --chown=appuser:appuser target/*.jar application.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "application.jar"]
