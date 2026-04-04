# Build
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests

# Runtime (Server)
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
# Only copy the result from the build stage
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

# Memory limits and port binding
ENTRYPOINT ["sh", "-c", "java -Xmx512m -Dserver.port=$PORT -jar app.jar"]