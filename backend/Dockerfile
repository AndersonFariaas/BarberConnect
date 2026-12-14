# BarberConnect · API (ambiente de demonstração: docker compose --profile app up -d --build)
# Contexto de build: a raiz do repositório, porque o pom.xml empacota database/migrations e database/seeds.

FROM eclipse-temurin:21-jdk AS build
# o Maven Wrapper confere o SHA-256 da distribuição .zip; sem unzip ele baixaria o .tar.gz e a conferência falharia
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
WORKDIR /app/backend
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
# camada só com as dependências: muda pouco e fica em cache entre builds
RUN ./mvnw -B -q dependency:go-offline
COPY database /app/database
COPY backend/src src
# os testes rodam fora da imagem (./mvnw verify, que precisa de Docker para o Testcontainers)
RUN ./mvnw -B -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --no-create-home barberconnect \
    && mkdir -p /app/uploads && chown barberconnect /app/uploads
WORKDIR /app
COPY --from=build /app/backend/target/barberconnect-backend-*.jar app.jar
USER barberconnect
ENV UPLOAD_DIR=/app/uploads
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
