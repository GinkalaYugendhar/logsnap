# syntax=docker/dockerfile:1.7

# ---------- 1. Build the React client ----------
FROM node:22-alpine AS web
WORKDIR /web
COPY frontend/package*.json ./
RUN if [ -f package-lock.json ]; then npm ci; else npm install; fi
COPY frontend/ ./
RUN npm run build

# ---------- 2. Build the Spring Boot jar (client is embedded as static resources) ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src ./src
COPY --from=web /web/dist ./src/main/resources/static
RUN mvn -B -q -DskipTests package && cp target/logsnap-*.jar app.jar

# ---------- 3. Minimal runtime image ----------
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S logsnap && adduser -S logsnap -G logsnap
WORKDIR /app
COPY --from=build /app/app.jar app.jar
USER logsnap
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT:-8080}/actuator/health" | grep -q '"UP"' || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
