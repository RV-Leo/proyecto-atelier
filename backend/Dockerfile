# Multi-stage build para reducir tamaño de imagen
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY . .
RUN chmod +x mvnw && ./mvnw package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Optimizado para 512MB (Render free tier)
ENV JAVA_TOOL_OPTIONS="-Xmx256m -Xms128m -XX:+UseSerialGC -XX:MaxMetaspaceSize=128m"
ENV SPRING_PROFILES_ACTIVE=supabase
ENV SERVER_PORT=${PORT:-8080}

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]