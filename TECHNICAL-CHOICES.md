# Technical choices

Each row is one decision.
We add a row when we make a decision.

| Choice | Option we rejected | Reason |
|---|---|---|
| Java 21 | Java 17 | Java 21 is the latest LTS version. It has modern language features. Spring Boot 3.5 supports it. |
| Spring Boot 3.5.16 | Spring Boot 4.2.0 (the latest version, the Initializr default) | The project stays on version 3.5.x. The site start.spring.io does not offer 3.5.x anymore. So we set the parent version by hand. We use the 3.5.x starter names (`web`, `validation`, `actuator`, `test`). We do not use the 4.x names (`webmvc`, `*-test`). |
| Maven (with the wrapper) | Gradle | Most Java developers know Maven. The `mvnw` wrapper fixes the Maven version. So everyone builds the project the same way. |
| H2 database, in memory | PostgreSQL in Docker | The spec asks for an embedded database as a bonus. Someone can run the app with no database to install. The data is lost when the app stops. This is fine for a test project. |
| Liquibase for the schema | Hibernate creates the tables (`ddl-auto=create`) | The schema lives in versioned files. Each change is a new changeset. Hibernate only checks the schema (`ddl-auto=validate`). |
| Liquibase changelog in YAML | XML or SQL | YAML is short and easy to read. |
| `open-in-view` off | The Spring Boot default (on) | The database session closes at the end of the service call. The web layer cannot run hidden SQL queries. |
| H2 console only in the `dev` profile | Console always on | The console gives full access to the database. Only developers need it. |
| GitHub Actions for the CI | GitLab CI | The code is on GitHub. The CI runs next to the code, with no extra account. |
| JaCoCo, report only | A coverage limit that blocks the build | The project has little code for now. A limit makes sense later. The report shows the real numbers. |
| MapStruct for the mapping | Mapping written by hand | MapStruct writes the mapping code at compile time. The build fails when a field is not mapped. The mapping stays in one place. 
| Contract first: the OpenAPI file is the source | Code first (the contract comes from the code) | The contract is written before the code. OpenAPI Generator makes the interface and the models from it. The code cannot drift from the contract. |
| Errors in the Problem Details format (RFC 9457) | A home-made error format | It is a standard. Spring supports it. Our handler extends `ResponseEntityExceptionHandler`, so Spring already handles 400, 405 and 415. |
| A lower-case copy of the name (`user_name_key`) with a unique constraint | A unique index on `LOWER(user_name)` | H2 and Liquibase do not give a simple index on `LOWER(...)`. The copy works on every database. The database refuses a duplicate even when two requests come at the same time. |
| Bean Validation annotations on the entity | Checks in the constructor | It is the usual way with JPA. Hibernate checks the entity before it writes it. |
| Error messages in English, with a fixed locale | Messages in the language of the machine | The answer is the same on every machine. |
