# Build stage: compile the Spring Boot server with Maven on JDK 27
FROM maven:3.10-eclipse-temurin-27 AS build
WORKDIR /app
COPY server/pom.xml server/pom.xml
# Cache dependencies between builds
RUN mvn -f server/pom.xml -B dependency:go-offline || true
COPY server/src server/src
COPY index.html styles.css script.js ./
# images folder may not exist yet; missing files are skipped
COPY assets* ./assets/
RUN mvn -f server/pom.xml -B -DskipTests package

# Run stage: slim runtime image
FROM eclipse-temurin:27-jre
WORKDIR /app
COPY --from=build /app/server/target/server-*.jar app.jar
EXPOSE 8080
# Render supplies $PORT; Spring reads it via server.port=${PORT:8080}
ENTRYPOINT ["java", "-jar", "app.jar"]
