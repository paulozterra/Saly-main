# Imagen de payments (linux/arm64). Se construye desde su propia carpeta:
#   docker build --platform linux/arm64 -f payments/Dockerfile -t saly-payments payments
# Salud: curl -fsS http://localhost:8080/q/health (dentro del contenedor).
# Sin base de datos ni AWS al arrancar; las migraciones las corre el despliegue.
FROM maven:3.9.11-eclipse-temurin-21@sha256:6fdc855a6ed81d288ca7ca37ac6ff5e9308b612485c0801d70b25a858c83d237 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -ntp -q dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -q -DskipTests package

# Solo el JRE y la app, con un usuario sin privilegios. La imagen base trae curl.
FROM eclipse-temurin:21.0.9_10-jre@sha256:d45e4719da1774b3abde398867f78a6d9b9afe4265f574f3d54062f6daeb00b3
RUN groupadd --system --gid 10001 app \
    && useradd --system --uid 10001 --gid app --home-dir /app --shell /usr/sbin/nologin app \
    && command -v curl
WORKDIR /app
COPY --from=build --chown=app:app /src/target/quarkus-app/ /app/
USER 10001:10001
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -fsS http://localhost:8080/q/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/quarkus-run.jar"]
