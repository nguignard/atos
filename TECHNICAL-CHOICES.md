# Technical choices

One decision per row, added as the decision is actually made.

| Choice | Alternative rejected | Rationale |
|---|---|---|
| Java 21 | Java 17 | Latest LTS; modern language features, supported by Spring Boot 3.5. |
| Spring Boot 3.5.16 | Spring Boot 4.2.0 (current latest, Initializr default) | Project stays on the 3.5.x line. start.spring.io no longer serves 3.5.x (it defaults to 4.2.0), so the parent version is pinned by hand and dependencies use the 3.5.x starter names (`web` / `validation` / `actuator` / `test`), not the 4.x ones (`webmvc`, `*-test`). |
| Maven (with wrapper) | Gradle | Ubiquitous; the `mvnw` wrapper pins the build-tool version so anyone builds the same way. |
