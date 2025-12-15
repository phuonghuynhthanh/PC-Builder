# syntax=docker/dockerfile:1

FROM node:24-alpine AS assets
WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci

COPY src/main/frontend ./src/main/frontend
COPY src/main/resources/templates ./src/main/resources/templates
RUN mkdir -p ./src/main/resources/static/css && npm run build:css

FROM maven:3.9.11-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY pom.xml ./
RUN mvn -B -DskipTests dependency:go-offline

COPY src ./src
COPY --from=assets /workspace/src/main/resources/static/css/app.css ./src/main/resources/static/css/app.css
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app

COPY --from=build --chown=spring:spring /workspace/target/WWW_18CTT_N1_BE-0.0.1-SNAPSHOT.jar /app/app.jar

USER spring:spring
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
