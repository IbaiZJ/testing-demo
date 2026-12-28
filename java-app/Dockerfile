# syntax=docker/dockerfile:1

############ Stage 1: build ############
FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /build

# Dependency definition only: this layer changes rarely.
# The cache mount keeps the downloaded libraries outside the image layers.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

# Source code: this layer changes often. The tests run in the pipeline, not here.
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp package -DskipTests

############ Stage 2: runtime ############
FROM eclipse-temurin:21-jre-alpine AS final
ARG APP_VERSION=0.0.0
LABEL org.opencontainers.image.version=${APP_VERSION} \
      org.opencontainers.image.source="https://github.com/IbaiZJ/testing-demo" \
      org.opencontainers.image.description="LendIt, sample application for automated testing"
WORKDIR /app

# The base image can be older than the latest security fixes of its packages.
# APP_VERSION changes with every commit, so this step is never taken from an old cache.
RUN apk upgrade --no-cache

RUN addgroup -S app && adduser -S -H -G app app

COPY --from=build /build/target/*.jar app.jar

USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
