# Stage 1: Build
FROM maven:3.8.5-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Run
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/rolify-scraper-1.0.0-jar-with-dependencies.jar app.jar
RUN mkdir -p /app/output

ENV DB_HOST=localhost \
    DB_PORT=3306 \
    DB_NAME=rolify \
    DB_USER=root \
    DB_PASS=password \
    CSV_DIR=/app/output \
    SAVE_DB=true \
    SAVE_CSV=true

ENTRYPOINT ["java", "-jar", "app.jar"]