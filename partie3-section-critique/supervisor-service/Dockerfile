# 1. Compilation avec Maven
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -q package

# 2. Exécution du jar
FROM eclipse-temurin:17-jre
COPY --from=build /app/target/supervisor-service-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
