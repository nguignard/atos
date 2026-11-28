# users-api

[![CI](https://github.com/nguignard/atos/actions/workflows/ci.yml/badge.svg)](https://github.com/nguignard/atos/actions/workflows/ci.yml)

A Spring Boot API to register users.
Java 25, Spring Boot 4.2, Maven.

## Build

You need JDK 25. The Maven wrapper downloads Maven.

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

## Use the API

### With Postman

1. Import `postman/users-api.postman_collection.json` in Postman.
2. Start the app (see Run).
3. Run the collection: click … next to the collection, then Run collection. Each request has a description and its own tests.
   Do not run it with Postman Flows: the requests share the variable `userId`, and a flow does not pass it on.

Run the collection on a fresh start of the app: restart the app before you run it again.
With Postman on the web, select the Desktop Agent: the Cloud Agent cannot call `localhost`.

### URLs

| Method | URL | Action | Answers |
|---|---|---|---|
| GET | `/actuator/health` | Check that the app runs | 200 |
| POST | `/api/users` | Register a user | 201, 400, 422 |
| GET | `/api/users/{id}` | Read a user | 200, 400, 404 |

### Who can register

A user has a user name, a birthdate and a country of residence. The three fields are required.
Two users can have the same name.

- The birthdate uses the format `yyyy-MM-dd`, and it must be in the past.
- The country is an ISO 3166-1 alpha-2 code, like `FR`. The app accepts `fr` and saves `FR`.
- Only adults who live in France can register. An adult is 18 or more, on the date of Paris.

A user can also give a phone number and a gender. These two fields are optional: without them, the answer shows `null`.

- The phone number uses the E.164 format: `+`, then the country code and the number, up to 15 digits, like `+33612345678`.
  Dots between the digits are allowed: the app saves `+33.6.12.34.56.78` as `+33612345678`.
- The gender is `MALE`, `FEMALE` or `OTHER`, in upper case.

| Case | Answer |
|---|---|
| A field is missing or not valid | 400, with the field and the reason |
| The user is under 18 | 422, `User must be an adult` |
| The country is not `FR` | 422, `User must live in France` |

Errors use the Problem Details format (RFC 9457).
The contract is `src/main/resources/openapi/users-api.yaml`.

With the `dev` profile, the app starts with two demo users, `alice` (id 1) and `bob` (id 2):
`java -jar target/users-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev`.

<sub>Without Postman: `curl -i -X POST http://localhost:8080/api/users -H "Content-Type: application/json" -d '{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}'`</sub>

## Security

The app uses Java 25, the latest long-term support version, and Spring Boot 4.2, the latest stable version.
We check every dependency for known vulnerabilities (CVE) with [OSV.dev](https://osv.dev), NVD and the alerts of the IDE.

Last check: 2026-11-27.

- Fixed: Tomcat is patched in the pom, because it faces the network.
- Removed: JSONassert, a test library that brought a CVE.
- Kept: 3 recent CVEs with no fix yet, in Tomcat, Jackson and Hibernate Validator. They do not touch this API.

[TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md#security) gives the details.

## Logs

Each call to the API writes one log line. An aspect (AOP) writes it, not the controllers.
The line gives the route, the HTTP status, the time in ms, the id and the names of the fields sent.
It never gives a value: no personal data in the logs.
A refused call (400, 404, 422, 500) also gets its line.
All the lines of one call share the same trace id.

The console shows text:

```
INFO … [6b0ad218c880295f500b9930c2640590-500b9930c2640590] … CallLoggingAspect : POST /api/users -> 201 in 22 ms id=1 fields=[birthdate, country, gender, phoneNumber, userName] (UserController.registerUser)
```

The file `logs/users-api.log` has the same lines in JSON (ECS format), for log tools:

```json
{"@timestamp":"2026-11-28T13:07:37.082Z","log":{"level":"INFO","logger":"fr.nguignard.users.interfaces.rest.CallLoggingAspect"},"service":{"name":"users-api"},"message":"POST /api/users -> 201 in 22 ms id=1 fields=[birthdate, country, gender, phoneNumber, userName] (UserController.registerUser)","traceId":"6b0ad218c880295f500b9930c2640590","spanId":"500b9930c2640590","ecs":{"version":"8.11"}}
```

## More

Coverage (JaCoCo, generated code excluded): instructions 99.9%, branches 86.3%, lines 100%.


[TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md) explains the technical choices.
