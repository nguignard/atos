FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /app
COPY . .
# The CI runs the tests before this job.
RUN sh ./mvnw -B package -DskipTests

FROM eclipse-temurin:25-jre-noble
WORKDIR /app
RUN useradd --system --no-create-home app && mkdir logs && chown app logs
COPY --from=build /app/target/users-api-*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
