# Imagem usada pela hospedagem (Render) para compilar e rodar o site.
# No seu computador continue usando o iniciar.cmd; este arquivo não é usado localmente.

# 1) Compila o projeto
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# 2) Roda o site
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /src/target/nucleo-viva-1.0.0.jar app.jar

# A hospedagem atende por HTTPS atrás de um proxy: cookie de sessão seguro
# e IP real do visitante no limite de tentativas de login.
ENV SERVER_SERVLET_SESSION_COOKIE_SECURE=true \
    SERVER_FORWARD_HEADERS_STRATEGY=native \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"

EXPOSE 3000
CMD ["java", "-jar", "app.jar"]
