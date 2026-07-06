# =============================================================================
# Multi-stage build. Runtime is a distroless, non-root JRE image.
#
# HARDENING BACKLOG (talking point): pin base images to a digest, e.g.
#   FROM maven:3.9-eclipse-temurin-21@sha256:<digest> AS build
# Digests are omitted here so the demo keeps building on a fresh clone; the
# pipeline's Trivy image scan + Dependabot (docker ecosystem) cover the drift.
# =============================================================================
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
# Resolve dependencies first for better layer caching
COPY pom.xml ./
RUN mvn -q -B -e dependency:go-offline
COPY src ./src
RUN mvn -q -B clean package -DskipTests

# ---- runtime: distroless, non-root, no shell, minimal attack surface ----
FROM gcr.io/distroless/java21-debian12:nonroot
WORKDIR /app
COPY --from=build /workspace/target/genesis-0.0.1-SNAPSHOT.jar /app/app.jar
USER nonroot
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
