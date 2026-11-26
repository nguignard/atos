# users-api

[![CI](https://github.com/nguignard/atos/actions/workflows/ci.yml/badge.svg)](https://github.com/nguignard/atos/actions/workflows/ci.yml)

A Spring Boot API to register users.
Java 21, Spring Boot 3.5, Maven.

## Build

You need JDK 21. The Maven wrapper downloads Maven.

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

The contract is `src/main/resources/openapi/users-api.yaml`.

### Register a user

```sh
curl -i -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"userName": "alice"}'
```

Answer `201 Created`, with the header `Location: /api/users/1`:

```json
{"id":1,"userName":"alice"}
```

The user name is required, with 50 characters at most.
The app removes the spaces around it.
It is unique, and the case does not count: `alice` and `Alice` are the same name.

### Errors

Errors use the Problem Details format (RFC 9457).

| Status | When |
|---|---|
| 400 | The input is not valid. The field `errors` says which field is wrong. |
| 409 | The user name is already taken. |

Example of a 400:

```json
{"type":"about:blank","title":"Bad Request","status":400,"detail":"Invalid request content.","instance":"/api/users","errors":[{"field":"userName","message":"must not be blank"}]}
```

## Postman

Import `postman/users-api.postman_collection.json` in Postman.
Start the app, then run the collection (restart the app before you run it again).
With Postman on the web, select the Desktop Agent: the Cloud Agent cannot call `localhost`.

## More

[TECHNICAL-CHOICES.md](TECHNICAL-CHOICES.md) explains the technical choices.
