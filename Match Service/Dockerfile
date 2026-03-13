# Multi-stage build for a Gradle (Kotlin) Spring Boot application

# Stage 1: build the application using Gradle wrapper
FROM gradle:7.6-jdk17 AS build
WORKDIR /home/gradle/project

# Copy gradle wrapper and build files first to leverage caching
COPY gradlew gradlew.bat ./
COPY gradle ./gradle
COPY build.gradle.kts settings.gradle.kts ./
# If you have additional gradle properties or scripts, add them to the context; skipped here if absent

# Copy the source code
COPY src ./src

# Ensure wrapper is executable and build the jar (skip tests for speed)
RUN chmod +x ./gradlew && \
    ./gradlew clean bootJar -x test --no-daemon

# Stage 2: create small runtime image
FROM eclipse-temurin:17-jdk
WORKDIR /app

# Install curl for healthchecks (keeps image small)
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

# Copy the jar built in the previous stage
ARG JAR_FILE=build/libs/*.jar
COPY --from=build /home/gradle/project/${JAR_FILE} /app/app.jar

# Create non-root user
RUN groupadd -r appuser && useradd -r -g appuser appuser && chown -R appuser:appuser /app
USER appuser

# Expose application port
EXPOSE 8080

# Default JVM options (can be overridden via docker-compose env JAVA_OPTS)
ENV JAVA_OPTS="-Xms256m -Xmx512m"

# Healthcheck (optional) — uses curl which is installed above
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# Run the application (allow overriding with JAVA_OPTS environment variable)
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
