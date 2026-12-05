FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY pom.xml .
RUN mvn --batch-mode dependency:go-offline
COPY src ./src
RUN mvn --batch-mode -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /app
RUN useradd --system --uid 10001 --create-home app
COPY --from=build /workspace/target/secretaria-backend-0.1.0-SNAPSHOT.jar app.jar
USER 10001
EXPOSE 3333
ENTRYPOINT ["java", "-jar", "app.jar"]
