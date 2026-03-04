FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -pl naming-server -am clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/naming-server/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
