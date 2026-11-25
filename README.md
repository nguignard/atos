# users-api

[![CI](https://github.com/nguignard/atos/actions/workflows/ci.yml/badge.svg)](https://github.com/nguignard/atos/actions/workflows/ci.yml)

This project is an API for user registration.
It uses Java 21, Spring Boot 3.5 and Maven.

The project has no business code for now.
It builds and it starts.
It has an embedded database, but no table yet.

## What you need

You need JDK 21.

You do not need Maven.
The Maven wrapper (`mvnw`) downloads Maven the first time.

## Build

On Linux, macOS or Git Bash:

```sh
./mvnw verify
```

On Windows (PowerShell or cmd):

```powershell
.\mvnw.cmd verify
```

This command compiles the code and runs the tests.
It creates the file `target/users-api-0.0.1-SNAPSHOT.jar`.

## Run

You can start the app from the code:

```sh
./mvnw spring-boot:run
```

You can also start the jar:

```sh
java -jar target/users-api-0.0.1-SNAPSHOT.jar
```

The app uses port 8080.
You can choose another port:

```sh
java -jar target/users-api-0.0.1-SNAPSHOT.jar --server.port=9090
```

## Health check

This command checks that the app is running:

```sh
curl http://localhost:8080/actuator/health
```

The app answers:

```json
{"status":"UP"}
```

## Database

The app uses an H2 database in memory.
You do not need to install a database.
The data is lost when the app stops.

Liquibase creates the schema when the app starts.
The changelog is in `src/main/resources/db/changelog/`.

## Dev profile

The `dev` profile turns on the H2 console.
The console is a web page to look at the database.

Start the app with the `dev` profile:

```sh
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Then open http://localhost:8080/h2-console and use these values:

| Field | Value |
|---|---|
| JDBC URL | `jdbc:h2:mem:users` |
| User Name | `sa` |
| Password | (empty) |

Without the `dev` profile, the console is off.

## CI and coverage

GitHub Actions builds and tests the project.
It runs on each push and each pull request to `dev` and `main`.

JaCoCo measures the test coverage.
After `./mvnw verify`, open `target/site/jacoco/index.html`.
On GitHub, each run has a `jacoco-report` artifact.

## More

The file [TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md) explains the technical choices.
