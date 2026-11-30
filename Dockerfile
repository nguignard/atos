FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /app
COPY . .
# The CI runs the tests before this job.
RUN sh ./mvnw -B package -DskipTests

FROM eclipse-temurin:25-jre-noble
WORKDIR /app
COPY --from=build /app/target/users-api-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
