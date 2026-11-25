# users-api

This project is an API for user registration.
It uses Java 21, Spring Boot 3.5 and Maven.

The project is empty for now.
It builds and it starts.
It has no business code and no database.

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

## More

The file [TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md) explains the technical choices.
