# Stage 1: Build Spring Boot executable JAR with bundled frontend static assets
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /workspace

COPY backend/hotel-management/gradle gradle
COPY backend/hotel-management/gradlew .
COPY backend/hotel-management/build.gradle .
COPY backend/hotel-management/settings.gradle .
COPY backend/hotel-management/src src
COPY frontend/ src/main/resources/static/

RUN chmod +x gradlew && ./gradlew bootJar --no-daemon -x test

# Stage 2: Lightweight Java 21 runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=builder /workspace/build/libs/*.jar app.jar

EXPOSE 8080

ENV JAVA_OPTS="-Xms128m -Xmx320m -XX:+UseSerialGC"
ENV SPRING_PROFILES_ACTIVE="prod"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dspring.profiles.active=$SPRING_PROFILES_ACTIVE -jar app.jar"]
