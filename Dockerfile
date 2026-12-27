# 1. Build the React app
FROM node:24-alpine AS web
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2. Build the Spring Boot jar with the React files inside it
FROM maven:3.9-eclipse-temurin-17 AS app
WORKDIR /app
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src ./src
COPY --from=web /web/dist ./src/main/resources/static
RUN mvn -B -q package -DskipTests

# 3. Run on a small Java 17 runtime, not as root
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=app /app/target/krikbuzz-live-*.jar app.jar
USER app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
ENV SPRING_PROFILES_ACTIVE=prod
HEALTHCHECK --interval=30s --start-period=60s CMD wget -qO- "http://localhost:${PORT:-8080}/api/health" || exit 1
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
