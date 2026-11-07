FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -S -g 10001 orbisly \
    && adduser -S -D -H -u 10001 -G orbisly orbisly \
    && mkdir -p /app/var/media \
    && chown -R 10001:10001 /app

COPY --chown=10001:10001 target/crm-api-0.1.0-SNAPSHOT.jar /app/app.jar

ENV MEDIA_ROOT=/app/var/media
EXPOSE 8080
USER 10001:10001

HEALTHCHECK --interval=30s --timeout=3s --start-period=45s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
