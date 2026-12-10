# Build stage: compile and package the jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -q -B package -DskipTests

# Run stage: only the JRE and the jar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/book-service-*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
