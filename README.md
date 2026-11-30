# users-api

[![CI](https://github.com/nguignard/atos/actions/workflows/ci.yml/badge.svg)](https://github.com/nguignard/atos/actions/workflows/ci.yml)

A Spring Boot API with two services: register a user, and display the details of a registered user.
Java 25, Spring Boot 4.2, Maven.

## Get the code

```sh
git clone https://github.com/nguignard/atos.git
cd atos
```

## Build

You need JDK 25, for example [Temurin 25](https://adoptium.net).
`java -version` must show version 25.
The Maven wrapper downloads Maven.

```sh
./mvnw verify
```

On Windows, use `.\mvnw.cmd verify`.
This command runs the tests and builds `target/users-api-0.0.1-SNAPSHOT.jar`.

## Run

```sh
java -jar target/users-api-0.0.1-SNAPSHOT.jar
```

The app uses port 8080.
The database is H2, in memory: there is nothing to install, and the data is lost when the app stops.

### With Docker

You need Docker, and no Java.

```sh
docker build -t users-api .
docker run --rm -p 8080:8080 users-api
```

The image has the app and its H2 database.
The data is lost when the container stops.
The app starts in about 11 seconds, thanks to a Java AOT cache made during the build.
The app does not run as root in the container.
The image is never pushed to a registry.

## Use the API

### With Swagger UI

1. Start the app (see Run).
2. Open `http://localhost:8080/swagger-ui/index.html` in a browser.
3. Click a service, then Try it out, then Execute.

The page shows the contract file, the source of truth. The app makes no second contract from the code.

### With Postman

1. Import `postman/users-api.postman_collection.json` in Postman.
2. Start the app (see Run).
3. Run the collection: click … next to the collection, then Run collection. Each request has a description and its own tests.
   Do not run it with Postman Flows: the requests share the variable `userId`, and a flow does not pass it on.

With Postman on the web, select the Desktop Agent: the Cloud Agent cannot call `localhost`.

The CI runs this collection with Newman against the Docker image, at each pull request.

### URLs

| Method | URL | Action | Answers |
|---|---|---|---|
| GET | `/actuator/health` | Check that the app runs | 200 |
| POST | `/api/users` | Register a user | 201, 400, 415, 422, 500 |
| GET | `/api/users/{id}` | Read a user | 200, 400, 404, 500 |
| GET | `/swagger-ui/index.html` | Read and try the API | 200 |
| GET | `/openapi/users-api.yaml` | Read the contract file | 200 |

Health, Swagger UI and the contract file are technical endpoints, not business services.

### Who can register

A user has a user name, a birthdate and a country of residence. The three fields are required.
The user name has 200 characters at most, spaces included. The app removes the spaces around it.
Two users can have the same name.

- The birthdate uses the format `yyyy-MM-dd`, and it must be in the past.
- The country is an ISO 3166-1 alpha-2 code, like `FR`. The app accepts `fr` and saves `FR`.
- Only adults who live in France can register: `FR` or an inhabited overseas territory (GP, MQ, GF, RE, YT, PM, BL, MF, WF, PF, NC).
- An adult is 18 or more, on the date of Paris.

A user can also give a phone number and a gender. These two fields are optional: without them, the answer shows `null`.
Leave an optional field out, or send null. An empty string gives 400.

- The phone number uses the E.164 format: `+`, then the country code and the number, up to 15 digits, like `+33612345678`.
  Dots between the digits are allowed: the app saves `+33.6.12.34.56.78` as `+33612345678`.
  The phone number is stored in strict E.164.
- The gender is `MALE`, `FEMALE` or `OTHER`, in upper case.

| Case | Answer |
|---|---|
| A field is missing or not valid | 400, with the field and the reason |
| The id is not a number of 1 or more | 400, field `id` |
| The user is under 18 | 422, `User must be an adult` |
| The country is not in France | 422, `User must live in France` |

Errors use the Problem Details format (RFC 9457).
The contract is `src/main/resources/static/openapi/users-api.yaml`.

With the `dev` profile, the app starts with two demo users, `alice` (id 1) and `bob` (id 2):
`java -jar target/users-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev`.
Bob has all the fields:

```sh
curl -i http://localhost:8080/api/users/2
```

```json
{"id":2,"userName":"bob","birthdate":"1985-09-23","country":"FR","phoneNumber":"+33612345678","gender":"MALE"}
```

With the `dev` profile, the H2 console is at `http://localhost:8080/h2-console`.
Use the JDBC URL `jdbc:h2:mem:users`, the user `sa` and no password.

### Without Postman (bash)

```sh
curl -i -X POST http://localhost:8080/api/users -H "Content-Type: application/json" -d '{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}'
```

The answer is 201, with the header `Location: /api/users/1`:

```json
{"id":1,"userName":"alice","birthdate":"2000-01-31","country":"FR","phoneNumber":null,"gender":null}
```

Then read the user:

```sh
curl -i http://localhost:8080/api/users/1
```

## Security

The app uses Java 25, the latest long-term support version, and Spring Boot 4.2, the latest stable version.
We checked the dependencies for known vulnerabilities (CVE) on 2026-11-30: one Tomcat CVE is left, with no fix released yet, and it does not touch this API.

[TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md#security) gives the details.

## Logs

An aspect (AOP) writes the log lines, not the controllers.
The line gives the route, the HTTP status, the time in ms, the id and the type of an error.
It never gives a value: no personal data in the logs.
The spec asks to log inputs and outputs: we log their references, not their values (GDPR).
The values are in the database, found by id.

One line per call; a call refused by the service (404, 422, 500) writes two: the cause, then the status.
A bad input (400) never reaches the controller: it writes one line, with the status.
Calls outside the routes of the API (unknown URL, 405) have no line.
The time runs from the controller call; a call refused before the controller shows the time of the error answer.
All the lines of one call share the same trace id.

The console shows text:

```
INFO … [6b0ad218c880295f500b9930c2640590-500b9930c2640590] … CallLoggingAspect : POST /api/users -> 201 in 22 ms id=1 (UserController.registerUser)
```

The file `logs/users-api.log` has the same lines in JSON (ECS format), for log tools:

```json
{"@timestamp":"2026-11-28T13:07:37.082Z","log":{"level":"INFO","logger":"fr.nguignard.users.interfaces.rest.CallLoggingAspect"},"service":{"name":"users-api"},"message":"POST /api/users -> 201 in 22 ms id=1 (UserController.registerUser)","traceId":"6b0ad218c880295f500b9930c2640590","spanId":"500b9930c2640590","ecs":{"version":"8.11"}}
```

## More

Coverage (JaCoCo, generated code excluded) on 2026-11-30: instructions 98.9%, branches 83.0%, lines 98.8%.
Each CI run keeps the full report as the `jacoco-report` artifact.


[TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md) explains the technical choices.

## License

No license: all rights reserved. The code is shared for review.
