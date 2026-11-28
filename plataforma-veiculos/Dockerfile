# =============================================================================
# Stage 1: Build com Maven 3.9 + Eclipse Temurin Java 21
# =============================================================================
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Copia o pom.xml primeiro para aproveitar o cache de dependências do Docker
COPY pom.xml ./
RUN mvn dependency:go-offline -B

# Copia o código-fonte e empacota o JAR executável do Spring Boot
COPY src ./src
RUN mvn clean package -DskipTests -B

# =============================================================================
# Stage 2: Runtime enxuto com Eclipse Temurin Java 21 JRE
# =============================================================================
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Cria usuário não-root para execução segura do container
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

# Respeita a porta dinâmica do Render (PORT) e permite ativar o perfil prod via SPRING_PROFILES_ACTIVE=prod
ENV PORT=8080 \
    SPRING_PROFILES_ACTIVE=prod \
    APP_SEED_ENABLED=true

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
