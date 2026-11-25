# Technical choices

Each row is one decision.
We add a row when we make a decision.

| Choice | Option we rejected | Reason |
|---|---|---|
| Java 21 | Java 17 | Java 21 is the latest LTS version. It has modern language features. Spring Boot 3.5 supports it. |
| Spring Boot 3.5.16 | Spring Boot 4.2.0 (the latest version, the Initializr default) | The project stays on version 3.5.x. The site start.spring.io does not offer 3.5.x anymore. So we set the parent version by hand. We use the 3.5.x starter names (`web`, `validation`, `actuator`, `test`). We do not use the 4.x names (`webmvc`, `*-test`). |
| Maven (with the wrapper) | Gradle | Most Java developers know Maven. The `mvnw` wrapper fixes the Maven version. So everyone builds the project the same way. |
