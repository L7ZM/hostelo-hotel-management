# syntax=docker/dockerfile:1
FROM node:22-bookworm-slim AS frontend
WORKDIR /src
COPY front/angular/package.json front/angular/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY front/angular/angular.json front/angular/tsconfig*.json ./
COPY front/angular/src/ ./src/
RUN npm run build -- --configuration production,hosting

FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /src
COPY Back/pom.xml ./
COPY Back/src/ ./src/
COPY --from=frontend /src/dist/angular/ ./src/main/resources/static/
COPY demo/rooms/ ./src/main/resources/showcase/
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN groupadd --system hostelo && useradd --system --gid hostelo hostelo
COPY --from=backend /src/target/hotel-0.0.1-SNAPSHOT.jar /app/hostelo.jar
COPY docker-entrypoint.sh /app/docker-entrypoint.sh
USER hostelo
ENV SPRING_PROFILES_ACTIVE=demo-hosting \
    JAVA_TOOL_OPTIONS="-Xms64m -Xmx240m -XX:+UseSerialGC -XX:ActiveProcessorCount=2"
EXPOSE 10000
ENTRYPOINT ["sh", "/app/docker-entrypoint.sh"]
