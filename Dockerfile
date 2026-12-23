# Stage 1: Build executable JAR using Maven + Eclipse Temurin JDK 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Cache dependencies first for faster rebuilds
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B package -DskipTests

# Stage 2: Lightweight production runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S kaam && adduser -S kaam -G kaam
RUN mkdir -p /app/uploads /app/data && chown -R kaam:kaam /app

COPY --from=build /app/target/kaamconnect.jar /app/kaamconnect.jar
USER kaam

ENV PORT=8080
ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT}/actuator/health" | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT} -jar /app/kaamconnect.jar"]
