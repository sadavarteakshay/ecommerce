# Stage 1: build the jar with Maven (dependencies are cached in their own layer)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Stage 2: small runtime image, runs as a non-root user
FROM eclipse-temurin:21-jre
# curl is only used by the HEALTHCHECK below
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --create-home app
USER app
WORKDIR /app
COPY --from=build /build/target/notification-service-*.jar app.jar
EXPOSE 8085
# Size the heap from the container's memory limit and exit (so it restarts) instead of limping on after OOM
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=10 \
  CMD curl -fs http://localhost:8085/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
