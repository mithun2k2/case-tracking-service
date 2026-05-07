# ── Stage 1: Build ──────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app
COPY gradlew .
COPY gradle gradle
COPY build.gradle .
COPY src src

RUN chmod +x gradlew && ./gradlew assemble --no-daemon -x test

# ── Stage 2: Runtime ─────────────────────────────────────────────────────────
# Production: use hmctspublic.azurecr.io/base/java:21-distroless
# Local dev:  eclipse-temurin:21-jre-alpine
FROM eclipse-temurin:21-jre-alpine

# Non-root user — security requirement for AKS pods
RUN addgroup -S hmcts && adduser -S hmcts -G hmcts
USER hmcts

WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar

# K8s liveness probe hits this — must return 200 for pod to receive traffic
HEALTHCHECK --interval=10s --timeout=10s --retries=10 \
  CMD wget -qO- http://localhost:4550/health || exit 1

EXPOSE 4550

# JVM tuning for containerised environments
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "/app/app.jar"]
