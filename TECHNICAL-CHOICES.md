# Technical choices

## Versions

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Java 25 (LTS)</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Java 21</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>The latest long-term support version: security fixes for years.</li><li>Its AOT cache makes the Docker image start faster.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Spring Boot 4.2</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Stay on Spring Boot 3.5</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Spring Boot 4.2, the latest stable version</li><li>A supported version keeps getting security fixes (until 2027-12, <a href="https://endoflife.date/spring-boot">endoflife.date</a>, read 2026-11-28).</li></ul></td></tr>
</table>

## Controller

**Controller, mapper, error handler, log aspect.** The controller implements the generated interface: it maps, calls a use case and builds the answer, with no business rule. Rejected: logic in the controller.

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>OpenAPI, springdoc (Swagger UI)</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Code first</li><li>Redoc: it can read the API, not try it</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Contract first: the OpenAPI file is the source, shown by Swagger UI (springdoc)</li><li>Single source of truth: the build fails if the controller no longer matches the contract.</li><li>Swagger UI shows this file: a reviewer tries the API in the browser.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>DTO</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>The entities in the whole API</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>API models: DTOs generated from the contract</li><li>The database can change without breaking the clients.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>MapStruct</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Mapping written by hand</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Mapper: MapStruct, called by the controller</li><li>Fail fast: the build fails if a field is not mapped.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Exceptions</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>An aspect on the controllers only</li><li>A home-made error format</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li><code>HandlerExceptionResolver</code>: the log aspect wraps it too, so a refused call has its log line</li><li>Problem Details (RFC 9457): a standard error format.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>AOP &amp; logs</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>A log call in each controller</li><li>The values, masked with ***</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Logs: an aspect (AOP) writes one line per call</li><li>References only (route, status, time, id): no personal data (GDPR).</li><li>No controller can forget its log line.</li></ul></td></tr>
</table>

## Service

**Services, commands, business exceptions.** Business rules, normalization and transactions live in one place, easy to test. Rejected: business rules in the controller or in the entity.

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Service</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Checks in the controller</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Business rules: in the service</li><li>The age rule needs the clock: a Spring bean gets it, an entity cannot.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Transaction</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>One transaction per call to the repository</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Transaction: one per use case, <code>@Transactional</code> on the service</li><li>The transaction is the use case. The read is read-only.</li></ul></td></tr>
</table>

## Domain

**The JPA entity is the domain model (light DDD).** YAGNI: a second model would only copy the first one. Rejected: a pure Java domain with its own mapping layer.

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Entities &amp; Bean Validation</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Checks in the constructor</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Invariants: Bean Validation annotations on the entity</li><li>Defense in depth: no bad row reaches the table, even if a check above is missed.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Spring Data JPA</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>SQL written by hand</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Repository: Spring Data</li><li>Spring Data binds the parameters: no SQL injection.</li></ul></td></tr>
</table>

## Database

**H2 in memory, schema made by Liquibase.** The data is gone when the app stops: fine for a test, not for real use. Rejected: postgreSQL in Docker.

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>H2</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>The H2 console always on</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>H2: an embedded database, with its console only in the <code>dev</code> profile</li><li>The spec asks for an embedded database “to facilitate the installation and execution by someone else”.</li><li>The console gives full access to the data: only in <code>dev</code> (security by default).</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Liquibase</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Hibernate creates the tables</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Liquibase: it makes the schema, Hibernate only checks it</li><li>The schema is versioned and the same everywhere.</li></ul></td></tr>
</table>

## Logs and tracing

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Micrometer Tracing</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>The OpenTelemetry bridge</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Trace id: Micrometer Tracing with Brave</li><li>YAGNI: we only need a trace id in the logs, and we export no trace.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Logback</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>JSON everywhere</li><li>Keep the logs forever</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Logback: text in the console, JSON (ECS) in <code>logs/users-api.log</code>, old files deleted after 7 days</li><li>People read the console, log tools (like Elasticsearch) read the file.</li></ul></td></tr>
</table>

## Build, tests and CI

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Test pyramid</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Only end-to-end tests</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Tests: one kind of test per layer, named after the behavior</li><li>Unit tests with Mockito for the services, <code>@WebMvcTest</code> for the controller, <code>@DataJpaTest</code> for the database, <code>@SpringBootTest</code> for a few end-to-end tests.</li><li>Each test checks one thing and runs fast, and its name says the behavior: <code>method_shouldX_whenY</code>.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>GitHub Actions</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>No CI, tests by hand</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>CI: GitHub Actions</li><li>The tests, then the Docker job, run on each pull request and push to <code>dev</code> and <code>main</code>: a problem is seen before the merge.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Docker</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Push the image to a registry</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Docker image: a multi-stage <code>Dockerfile</code>, never pushed</li><li>Anyone can build and run the app without Java.</li><li>The app does not run as root, the base images are pinned by digest, and a Java AOT cache makes the app start faster.</li></ul></td></tr>
</table>

## Security

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>GDPR</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Log the values, masked with ***</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>GDPR: no personal data in the logs</li><li>The logs keep only references (route, status, time, id).</li><li>No field without a use in the user model (data minimization).</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>OSV.dev, NVD</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>A scanner in the CI</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Check: by hand on OSV.dev and NVD (last check 2026-11-30)</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Known limits</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Spring Security</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Known limits: the spec asks for no security layer</li><li>Tomcat 11.0.29, set in the pom, closes the holes of the Tomcat of Spring Boot 4.2.0. It keeps CVE-2026-133325, in cluster code the app does not use; the fix (11.0.30) is not out yet.</li><li>No authentication: anyone can read a user by id.</li><li>No security headers (<code>nosniff</code>, <code>no-store</code>).</li><li>Swagger UI is on in every profile: the contract is public.</li><li>A real API needs them.</li></ul></td></tr>
</table>

## Rules of the spec

<table width="100%">
<tr><th width="150">Technical choice</th><th width="210">Rejected option</th><th width="440">Reasons and secondary choices</th></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Adult French residents</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>The date of the server</li><li>The nationality</li><li><code>FR</code> only</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Adult: 18 or more on the date of Paris. French resident: the country of residence is <code>FR</code> or an inhabited overseas territory</li><li>The same date whatever the time zone of the server.</li><li>The spec says residents, not citizens.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>User fields</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>A unique name (409)</li><li>The French national format</li><li>Free text</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>User name not unique, phone number in E.164, gender <code>MALE</code>, <code>FEMALE</code> or <code>OTHER</code></li><li>YAGNI: the spec does not ask for a unique name.</li><li>E.164 is an international standard, with no extra library.</li><li>A closed list of genders gives a clear 400 and clean data.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>400 / 422</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>400 for both</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>400 for a badly written request, with each wrong field. 422 for a refused user</li><li>The client knows if it must fix its request or if the user is refused.</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Logs of inputs and outputs</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Log the values</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>Inputs and outputs logged by reference (route, id, status, time), never by value</li><li>The values are personal data (GDPR).</li></ul></td></tr>
<tr><td valign="top" style="vertical-align: top;"><ul><li>Enrich the model</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>More fields in the user model</li></ul></td><td valign="top" style="vertical-align: top;"><ul><li>We enrich the project, not the user model: a Docker image, Swagger UI, a CI with Newman and JaCoCo, a trace id and JSON logs, demo users</li><li>The extras make the app easy to run, to try and to check.</li></ul></td></tr>
</table>
