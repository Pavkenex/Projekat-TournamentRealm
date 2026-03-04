FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -pl reward-service -am clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/reward-service/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
