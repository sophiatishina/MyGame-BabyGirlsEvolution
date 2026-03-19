# ── Stage 1: build ──────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy Gradle wrapper and config first (layer-caching)
COPY gradlew gradlew.bat ./
COPY gradle/ gradle/
COPY build.gradle settings.gradle gradle.properties ./

# Copy all subprojects needed by the server
COPY shared/ shared/
COPY core/ core/
COPY server/ server/
COPY assets/ assets/

# Make gradlew executable and build the server fat-JAR
RUN chmod +x gradlew && ./gradlew :server:jar --no-daemon -q

# ── Stage 2: run ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=builder /build/server/build/libs/example-game-*.jar server.jar

EXPOSE 54555/tcp
EXPOSE 54777/udp

ENTRYPOINT ["java", "-jar", "server.jar"]