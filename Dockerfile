# Multi-stage build for any RideFlow microservice
# Usage:
#   docker build --build-arg SERVICE_MODULE=services/trip-service -t rideflow/trip-service .

FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /build

ARG SERVICE_MODULE=services/trip-service

COPY pom.xml .
COPY mvnw .
COPY mvnw.cmd .
COPY .mvn .mvn
COPY platform platform
COPY services services

RUN chmod +x mvnw && ./mvnw clean package -pl ${SERVICE_MODULE} -am -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

ARG SERVICE_MODULE=services/trip-service
COPY --from=build /build/${SERVICE_MODULE}/target/*-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-jar", "app.jar"]
