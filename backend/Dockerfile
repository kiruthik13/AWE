# Multi-stage build for AWE Java Spring Boot 3.4 Modular Monolith
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copy parent and module POMs
COPY pom.xml ./
COPY src/awe-domain/pom.xml src/awe-domain/
COPY src/awe-application/pom.xml src/awe-application/
COPY src/awe-infrastructure/pom.xml src/awe-infrastructure/
COPY src/awe-worker/pom.xml src/awe-worker/
COPY src/awe-api/pom.xml src/awe-api/
COPY tests/awe-unit-tests/pom.xml tests/awe-unit-tests/
COPY tests/awe-integration-tests/pom.xml tests/awe-integration-tests/
COPY tests/awe-architecture-tests/pom.xml tests/awe-architecture-tests/

# Copy source code and package the API executable JAR
COPY src/ src/
COPY tests/ tests/
RUN mvn -pl src/awe-api -am package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/src/awe-api/target/awe-api-3.1.0-exec.jar app.jar

EXPOSE 5000
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-5000} -jar app.jar"]
