# Technical choices

Each row is one decision.
We add a row when we make a decision.

## Database

| Choice | Option we rejected | Reason |
|---|---|---|
| H2 database, in memory | PostgreSQL in Docker | The spec asks for an embedded database. Nothing to install. |
| Liquibase for the schema | Hibernate creates the tables | The schema lives in versioned files. Hibernate only checks it. |
| Liquibase changelog in YAML | XML or SQL | YAML is short and easy to read. |
| `open-in-view` off | The Spring Boot default (on) | The web layer cannot run hidden SQL queries. |
| H2 console only in the `dev` profile | Console always on | The console gives full access to the database. |
| Demo users only in the `dev` profile | Demo users in every run | Liquibase runs a changeset with the `dev` context only in `dev`. |
| A lower-case copy of the name (`user_name_key`), unique | A unique index on `LOWER(user_name)` | H2 has no index on an expression like `LOWER(...)`. |

## API

| Choice | Option we rejected | Reason |
|---|---|---|
| Contract first: the OpenAPI file is the source | Code first | The code is generated from the contract, so it cannot drift. |
| Errors in the Problem Details format (RFC 9457) | A home-made error format | It is a standard, and Spring supports it. |
| No check of the responses at run time | A library that checks each response | The response class is generated, and the tests check the bodies. |
| Error messages in English, with a fixed locale | The language of the machine | The answer is the same on every machine. |

## Code

| Choice | Option we rejected | Reason |
|---|---|---|
| Java 21 | Java 17 | The latest LTS version. Spring Boot 3.5 supports it. |
| Spring Boot 3.5.16, set by hand | Spring Boot 4.2.0 | The project stays on 3.5.x, with the 3.5.x starter names. |
| MapStruct for the mapping | Mapping written by hand | The build fails when a field is not mapped. |
| Bean Validation annotations on the entity | Checks in the constructor | The usual way with JPA. Hibernate checks before it writes. |

## Build, tests and CI

| Choice | Option we rejected | Reason |
|---|---|---|
| Maven, with the wrapper | Gradle | Most Java developers know Maven. `mvnw` fixes its version. |
| GitHub Actions for the CI | GitLab CI | The CI runs next to the code, with no extra account. |
| JaCoCo, report only | A coverage limit that blocks the build | Little code for now. The report shows the real numbers. |
