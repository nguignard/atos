# users-api

A Spring Boot API with two services: register a user, and display the details of a registered user.
Java 25, Spring Boot 4.2, Maven.

## Get the code

```sh
git clone https://github.com/nguignard/atos.git
cd atos
```

## Build

You need JDK 25, for example [Temurin 25](https://adoptium.net).
The Maven wrapper downloads Maven.
Check the Java version with `./mvnw -v` (on Windows: `.\mvnw.cmd -v`): it must show `Java version: 25`.
Maven uses `JAVA_HOME` first, then the `java` of the `PATH`.

```sh
./mvnw verify
```

On Windows, use `.\mvnw.cmd verify`.
This command runs the 92 tests and builds `target/users-api-0.0.1-SNAPSHOT.jar`.

## Run

```sh
java -jar target/users-api-0.0.1-SNAPSHOT.jar
```

The app uses port 8080.
The database is H2. It runs in memory: there is nothing to install.
The data is lost when the app stops.

### With the demo users

```sh
java -jar target/users-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

The `dev` profile starts the app with two demo users, `alice` (id 1) and `bob` (id 2).
It also opens the H2 console at `http://localhost:8080/h2-console`.
Use the JDBC URL `jdbc:h2:mem:users`, the user `sa` and no password.

### With Docker

You need Docker, and no Java.

```sh
docker build -t users-api .
docker run --rm -p 8080:8080 users-api
```

With the demo users: `docker run --rm -p 8080:8080 users-api --spring.profiles.active=dev`.

The image has the app and its H2 database. The data is lost when the container stops.
The Docker build does not run the tests: the CI runs them first.
A Java AOT cache, made during the build, makes the app start faster.
The app does not run as root in the container.
The image is never pushed to a registry.

## Use the API

### With Swagger UI

1. Start the app (see [Run](#run)).
2. Open `http://localhost:8080/swagger-ui/index.html` in a browser.
3. Click a service, then Try it out, then Execute.

Swagger UI reads the contract file, the source of truth. The app does not make a second contract from the code.

### With Postman

1. Import `postman/users-api.postman_collection.json` in Postman.
2. Start the app (see [Run](#run)).
3. Run the collection: click the three dots next to the collection, then Run collection. Each request has a description and its own tests.
   Do not run it with Postman Flows: the requests share the variable `userId`, and a flow does not pass it on.

With Postman on the web, select the Desktop Agent: the Cloud Agent cannot call `localhost`.

The CI runs this collection with Newman against the Docker image, at each pull request and each push to `dev` or `main`.

### With curl

Start the app without a profile: the first new user gets id 1.
On Windows, run these commands in Git Bash.

```sh
curl -i -X POST http://localhost:8080/api/users -H "Content-Type: application/json" -d '{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}'
```

The answer is 201, with the header `Location: /api/users/1`:

```json
{"id":1,"userName":"alice","birthdate":"2000-01-31","country":"FR","gender":null,"phoneNumber":null}
```

Then read the user:

```sh
curl -i http://localhost:8080/api/users/1
```

### URLs

| Method | URL | Action | Status codes |
|---|---|---|---|
| GET | `/actuator/health` | Check that the app runs | 200 |
| POST | `/api/users` | Register a user | 201, 400, 415, 422, 500 |
| GET | `/api/users/{id}` | Display the details of a user | 200, 400, 404, 500 |
| GET | `/swagger-ui/index.html` | Read and try the API | 200 |
| GET | `/openapi/users-api.yaml` | Read the contract file | 200 |

Errors use the Problem Details format (RFC 9457).
Health, Swagger UI and the contract file are technical endpoints, not business services.
The contract is `src/main/resources/static/openapi/users-api.yaml`.

### Who can register

A user has a user name, a birthdate and a country of residence. The three fields are required.
The user name has 200 characters at most, spaces included. The app removes the spaces around it.
Two users can have the same name.

- The birthdate uses the format `yyyy-MM-dd`, and it must be in the past.
- The country is an ISO 3166-1 alpha-2 code, like `FR`. The app accepts `fr` and saves `FR`.
- Only adults who live in France can register: `FR` or an inhabited overseas territory (GP, MQ, GF, RE, YT, PM, BL, MF, WF, PF, NC).
- An adult is 18 or more, on the date of Paris.
- A minor gets 422 `User must be an adult`; a user who lives outside France gets 422 `User must live in France`.

A user can also give a phone number and a gender. These two fields are optional: without them, the answer shows `null`.
Leave an optional field out, or send null. An empty string gives 400.

- The phone number uses the E.164 format: `+`, then the country code and the number, up to 15 digits, like `+33612345678`.
  Dots between the digits are allowed: the app saves `+33.6.12.34.56.78` as `+33612345678`.
  The app checks the shape of the number only, not that the number exists.
- The gender is `MALE`, `FEMALE` or `OTHER`, in upper case.

Bob, a demo user of the `dev` profile, has all the fields:

```json
{"id":2,"userName":"bob","birthdate":"1985-09-23","country":"FR","gender":"MALE","phoneNumber":"+33612345678"}
```

A user with no birthdate and no country gets 400, with each field and the reason:

```sh
curl -i -X POST http://localhost:8080/api/users -H "Content-Type: application/json" -d '{"userName": "alice"}'
```

```json
{"detail":"Invalid request content.","status":400,"title":"Bad Request","errors":[{"field":"birthdate","message":"is required"},{"field":"country","message":"is required"}]}
```

## Security and logs

Java 25 (long-term support) and Spring Boot 4.2.0, the latest stable version on 2026-11-30.
Known vulnerabilities (CVE) checked on 2026-11-30: one Tomcat CVE is left, with no fix yet, in cluster code the app does not use ([details](TECHNICAL-CHOICES.md#security)).

An aspect (AOP) logs each call of the users API: the route, the HTTP status, the time in ms and the id.
It logs no personal data (GDPR): we log references to the inputs and outputs, not their values.
[TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md) gives the details.

The console shows text:

```
INFO … [6b0eb5e2ef96e66db43e9c46093105ab-b43e9c46093105ab] … CallLoggingAspect : POST /api/users -> 201 in 276 ms id=1 (UserController.registerUser)
```

The file `logs/users-api.log` has the same lines in JSON (ECS format), for log tools:

```json
{"@timestamp":"2026-12-01T11:56:18.786695400Z","log":{"level":"INFO","logger":"fr.nguignard.users.interfaces.rest.CallLoggingAspect"},"process":{"pid":23828,"thread":{"name":"http-nio-8080-exec-2"}},"service":{"name":"users-api","version":"0.0.1-SNAPSHOT"},"message":"POST /api/users -> 201 in 276 ms id=1 (UserController.registerUser)","traceId":"6b0eb5e2ef96e66db43e9c46093105ab","spanId":"b43e9c46093105ab","ecs":{"version":"8.11"}}
```

## Tests

- 92 tests: unit (Mockito), web (`@WebMvcTest`), database (`@DataJpaTest`) and end-to-end (`@SpringBootTest`).
- JaCoCo coverage on 2026-12-01: instructions 98.9%, branches 83.0%, lines 98.8% (report: `target/site/jacoco/index.html`).

## Technical choices

[TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md) explains the technical choices, layer by layer, and how we read the rules of the spec.

## License

No license: all rights reserved. The code is shared for review.
