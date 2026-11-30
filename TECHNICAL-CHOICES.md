# Technical choices

One table per layer, then the choices across the layers, then how we read the rules of the spec.
Each row: the subject and our choice, the option we rejected, and why.

## Layer <code>interfaces.rest</code>: HTTP only

**Controller, mapper, error handler, log aspect.** The controller implements the generated interface and only calls a use case. The HTTP details stay out of the business code. Rejected: logic in the controller.

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>OpenAPI</li></ul></td><td style="vertical-align: top;"><ul><li>Code first</li></ul></td><td style="vertical-align: top;"><ul><li>Contract first: the OpenAPI file is the source</li><li>Single source of truth: the build fails if the code drifts from the contract.</li><li>It generates the API interface and the models of the server.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>springdoc (Swagger UI)</li></ul></td><td style="vertical-align: top;"><ul><li>Redoc: it can read the API, not try it</li><li>The Swagger UI webjar alone: our own page to keep up to date</li></ul></td><td style="vertical-align: top;"><ul><li>Docs: Swagger UI from springdoc, on the contract file</li><li>A reviewer reads and tries the API in the browser, with no other tool.</li><li>Single source of truth: <code>/v3/api-docs</code> is off, so no second contract comes from the code.</li><li>springdoc turns off the page with <code>/v3/api-docs</code>: three beans from its FAQ bring the page back.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>DTO</li></ul></td><td style="vertical-align: top;"><ul><li>The entities in the whole API</li></ul></td><td style="vertical-align: top;"><ul><li>API models: DTOs generated from the contract</li><li>The API shows only the fields it needs (security).</li><li>The database can change without breaking the clients.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>MapStruct</li></ul></td><td style="vertical-align: top;"><ul><li>Mapping written by hand</li></ul></td><td style="vertical-align: top;"><ul><li>Mapper: MapStruct, called by the controller</li><li>Fail fast: the build fails if a field is not mapped, in either direction.</li><li>Less code to write and to test.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Problem Details</li></ul></td><td style="vertical-align: top;"><ul><li>A home-made error format</li></ul></td><td style="vertical-align: top;"><ul><li>Errors: Problem Details (RFC 9457)</li><li>A standard that clients and tools know.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Problem Details fields</li></ul></td><td style="vertical-align: top;"><ul><li>Fill them in the error handler</li></ul></td><td style="vertical-align: top;"><ul><li>Error fields: no <code>type</code> and no <code>instance</code>, as Spring 7 does</li><li>KISS: the RFC makes them optional, and they tell the client nothing new.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>errorId</li></ul></td><td style="vertical-align: top;"><ul><li>The message of the exception in the answer or the log</li></ul></td><td style="vertical-align: top;"><ul><li>Unexpected error (500): a random <code>errorId</code> in the answer and in the log</li><li>The message can hold personal data: the log keeps only the type and the stack.</li><li>The <code>errorId</code> links the answer of the client to its log line.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Spring answers</li></ul></td><td style="vertical-align: top;"><ul><li>Write each of them for each route</li></ul></td><td style="vertical-align: top;"><ul><li>Answers of Spring (405, 406, 415 on a GET): not all in the contract</li><li>KISS: Spring gives the same standard answers for every route.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Locale</li></ul></td><td style="vertical-align: top;"><ul><li>The language of the machine</li></ul></td><td style="vertical-align: top;"><ul><li>Error messages: English, with a fixed locale</li><li>The same answer on every machine.</li><li>Limit: a check of the entity still uses the language of the machine (a rare case).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>AOP</li></ul></td><td style="vertical-align: top;"><ul><li>A log call in each controller</li></ul></td><td style="vertical-align: top;"><ul><li>Log line: one per call, written by an aspect (AOP)</li><li>The controllers keep no log code.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Log content</li></ul></td><td style="vertical-align: top;"><ul><li>The values, masked with ***</li></ul></td><td style="vertical-align: top;"><ul><li>Log content: references only (route, status, time, id, type of an error)</li><li>No personal data in the logs (GDPR).</li><li>No text from the client (log forging).</li><li>Sources: GDPR article 5.1.c (data minimization), <a href="https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html">OWASP Logging Cheat Sheet</a>.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>HandlerExceptionResolver</li></ul></td><td style="vertical-align: top;"><ul><li>An aspect on the controllers only</li></ul></td><td style="vertical-align: top;"><ul><li>Refused calls: the aspect also wraps the Spring exception resolver</li><li>A bad input (400) never reaches the controller, so it would have no line.</li></ul></td></tr>
</table>

## Layer <code>application</code>: the use cases

**Services, commands, business exceptions.** Business rules, normalization and transactions live in one place, easy to test. Rejected: rules spread in the controller and the entity.

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>Service</li></ul></td><td style="vertical-align: top;"><ul><li>Checks in the controller or the constructor</li></ul></td><td style="vertical-align: top;"><ul><li>Business rules: in the service</li><li>The rules need the clock and the country: the service has them.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Entity</li></ul></td><td style="vertical-align: top;"><ul><li>A record of the application layer</li></ul></td><td style="vertical-align: top;"><ul><li>Between service and controller: the entity, mapped to the DTO in the controller</li><li>YAGNI: the mapper already keeps the entity out of the API.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Clock</li></ul></td><td style="vertical-align: top;"><ul><li><code>LocalDate.now()</code> in the service</li></ul></td><td style="vertical-align: top;"><ul><li>Time: a <code>Clock</code> given to the service, zone Europe/Paris</li><li>Testable, and the same date whatever the time zone of the server.</li><li>Limit: overseas France can be up to 11 hours away from Paris (KISS).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Transaction</li></ul></td><td style="vertical-align: top;"><ul><li>One transaction per call to the repository</li></ul></td><td style="vertical-align: top;"><ul><li>Transaction: one per use case, <code>@Transactional</code> on the service</li><li>The transaction is the use case: its boundary is the service, the usual place.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Optional</li></ul></td><td style="vertical-align: top;"><ul><li><code>Optional</code> on fields and getters</li></ul></td><td style="vertical-align: top;"><ul><li>Optional: only <code>findById</code> of the repository, unwrapped by the service</li><li>A missing user becomes a 404 in one place.</li><li>An optional field is simply <code>null</code>, as in the JSON.</li></ul></td></tr>
</table>

## Layer <code>domain</code>: the entity and its repository

**The JPA entity is the domain model (light DDD).** YAGNI: a second model would only copy the first one. Rejected: a pure Java domain with its own mapping layer.

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>Model</li></ul></td><td style="vertical-align: top;"><ul><li>More fields (email, address, registeredAt)</li></ul></td><td style="vertical-align: top;"><ul><li>Model: only the fields of the spec, plus a generated id</li><li>YAGNI and GDPR data minimization: no field without a use.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Bean Validation</li></ul></td><td style="vertical-align: top;"><ul><li>Checks in the constructor</li></ul></td><td style="vertical-align: top;"><ul><li>Invariants: Bean Validation annotations on the entity</li><li>Fail fast: Hibernate checks them before each insert.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Spring Data JPA</li></ul></td><td style="vertical-align: top;"><ul><li>The Criteria API</li><li>SQL written by hand</li></ul></td><td style="vertical-align: top;"><ul><li>Repository: Spring Data</li><li>Spring Data binds the parameters, so no SQL injection; the Criteria API only if we need dynamic queries (YAGNI).</li></ul></td></tr>
</table>

## Database

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>H2</li></ul></td><td style="vertical-align: top;"><ul><li>PostgreSQL in Docker</li><li>The H2 console always on</li></ul></td><td style="vertical-align: top;"><ul><li>H2, in memory</li><li>Nothing to install for the reader, as the spec asks.</li><li>The data is gone when the app stops: fine for a test, not for real use.</li><li>The console only in the <code>dev</code> profile: it gives full access to the data (security by default).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Liquibase</li></ul></td><td style="vertical-align: top;"><ul><li>Hibernate creates the tables</li><li>Changelogs in XML or SQL</li></ul></td><td style="vertical-align: top;"><ul><li>Liquibase: it makes the schema, Hibernate only checks it</li><li>The schema is versioned and the same everywhere.</li><li>The app fails fast if a table or a column is missing (the lengths are not checked).</li><li>Changelogs in YAML: short and easy to read.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>JPA</li></ul></td><td style="vertical-align: top;"><ul><li>The Spring Boot default (on)</li></ul></td><td style="vertical-align: top;"><ul><li>JPA: <code>open-in-view</code> off</li><li>The controller cannot lazy load entities after the transaction.</li></ul></td></tr>
</table>

## Versions

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>Java 25 (LTS)</li></ul></td><td style="vertical-align: top;"><ul><li>Java 21</li></ul></td><td style="vertical-align: top;"><ul><li>The latest long-term support version: security fixes for years.</li><li>Modern features of the language.</li><li>Temurin 25 is supported until 2033-09 (<a href="https://endoflife.date/eclipse-temurin">endoflife.date</a>, read 2026-11-28).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Spring Boot 4.2</li></ul></td><td style="vertical-align: top;"><ul><li>Stay on Spring Boot 3.5 and patch the versions in the pom</li></ul></td><td style="vertical-align: top;"><ul><li>Spring Boot 4.2, the latest stable version</li><li>A supported version keeps getting security fixes.</li><li>Spring Boot 4.2 is supported until 2027-12 (<a href="https://endoflife.date/spring-boot">endoflife.date</a>, read 2026-11-28).</li></ul></td></tr>
</table>

## Logs and tracing

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>Micrometer Tracing</li></ul></td><td style="vertical-align: top;"><ul><li>OpenTelemetry</li></ul></td><td style="vertical-align: top;"><ul><li>Trace id: Micrometer Tracing with Brave</li><li>OpenTelemetry is the standard to export traces, and we export nothing (YAGNI).</li><li>The trace follows W3C Trace Context, the Spring Boot default: an incoming <code>traceparent</code> is reused. No test for it (test budget).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Logback</li></ul></td><td style="vertical-align: top;"><ul><li>JSON everywhere</li></ul></td><td style="vertical-align: top;"><ul><li>Format: text in the console, JSON (ECS) in <code>logs/users-api.log</code></li><li>People read the console, log tools read the file.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Developer log</li></ul></td><td style="vertical-align: top;"><ul><li>A security log and an audit log now</li></ul></td><td style="vertical-align: top;"><ul><li>Other logs: one log for developers</li><li>YAGNI: they can be added on the same principle when needed.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Log retention</li></ul></td><td style="vertical-align: top;"><ul><li>Keep the logs forever</li></ul></td><td style="vertical-align: top;"><ul><li>Log files: 7 old files kept, the Spring Boot default written in the properties</li><li>Old logs are deleted: less personal risk, and the disk does not fill up.</li></ul></td></tr>
</table>

## Build, tests and CI

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>Maven</li></ul></td><td style="vertical-align: top;"><ul><li>Gradle</li></ul></td><td style="vertical-align: top;"><ul><li>Build: Maven, with the wrapper</li><li>Most Java developers know it, and the version is the same everywhere.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Compiler warnings</li></ul></td><td style="vertical-align: top;"><ul><li>Only the warnings of the IDE</li></ul></td><td style="vertical-align: top;"><ul><li>Deprecations: shown by the build</li><li>We fix deprecated code before an upgrade breaks it.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>RestTestClient</li></ul></td><td style="vertical-align: top;"><ul><li><code>TestRestTemplate</code></li></ul></td><td style="vertical-align: top;"><ul><li>HTTP tests: <code>RestTestClient</code></li><li><code>TestRestTemplate</code> will be removed.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>jsonPath</li></ul></td><td style="vertical-align: top;"><ul><li>JSONassert</li></ul></td><td style="vertical-align: top;"><ul><li>JSON tests: <code>jsonPath</code></li><li>One library less (it brought a CVE), and the same strict check.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>GitHub Actions</li></ul></td><td style="vertical-align: top;"><ul><li>GitLab CI</li></ul></td><td style="vertical-align: top;"><ul><li>CI: GitHub Actions</li><li>Fast feedback on each pull request, next to the code.</li><li>Tests run on each pull request and push to <code>dev</code> and <code>main</code>, then the Docker job: a problem is seen before the merge.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Docker</li></ul></td><td style="vertical-align: top;"><ul><li>Push the image to a registry</li><li>Buildpacks</li></ul></td><td style="vertical-align: top;"><ul><li>Docker image: a multi-stage <code>Dockerfile</code></li><li>Anyone can start the app with one command, without Java.</li><li>The app does not run as root: a hole in the app gives almost no rights.</li><li>The base images are pinned by tag and digest: the same build gives the same image.</li><li>Spring Boot layers and a Java AOT cache: on our machine, the app starts in about 11 s instead of 20 s.</li><li>The image is never pushed: there is no cloud in this project.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Newman</li></ul></td><td style="vertical-align: top;"><ul><li>Run the collection by hand only</li><li>The <code>postman/newman</code> image (not updated since 2024)</li></ul></td><td style="vertical-align: top;"><ul><li>Postman in the CI: Newman</li><li>Each CI run takes about one minute more, but the Postman collection asked by the spec is proved at each pull request.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>JaCoCo</li></ul></td><td style="vertical-align: top;"><ul><li>A coverage limit that blocks the build</li></ul></td><td style="vertical-align: top;"><ul><li>Coverage: JaCoCo, report only</li><li>Coverage is a guide, not a goal.</li></ul></td></tr>
</table>

## Security

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>OSV.dev, NVD</li></ul></td><td style="vertical-align: top;"><ul><li>One source only</li></ul></td><td style="vertical-align: top;"><ul><li>Check: OSV.dev, NVD and the alerts of the IDE (last check 2026-11-30)</li><li>One source can be late. The date says when the check was true.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Tomcat 11.0.29</li></ul></td><td style="vertical-align: top;"><ul><li>The Tomcat of Spring Boot 4.2.0</li></ul></td><td style="vertical-align: top;"><ul><li>Tomcat: 11.0.29, set in the pom</li><li>Tomcat faces the network: its known holes are closed, except one (below).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>CVE-2026-133325</li></ul></td><td style="vertical-align: top;"><ul><li>Remove Tomcat</li></ul></td><td style="vertical-align: top;"><ul><li>Kept: Tomcat CVE-2026-133325</li><li>Not used here: no Tomcat cluster.</li><li>Its fix (11.0.30) is not released yet: we take it when it is out.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>GDPR rights</li></ul></td><td style="vertical-align: top;"><ul><li>A service to export or delete a user</li></ul></td><td style="vertical-align: top;"><ul><li>Personal data rights (access, delete): out of scope</li><li>The spec asks for no such service. A real app needs it (GDPR articles 15 and 17).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Body size</li></ul></td><td style="vertical-align: top;"><ul><li>A filter that answers 413</li></ul></td><td style="vertical-align: top;"><ul><li>Body size: no limit in the app</li><li>A reverse proxy limits the body size in a real deployment.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Swagger UI</li></ul></td><td style="vertical-align: top;"><ul><li>Only in the <code>dev</code> profile</li></ul></td><td style="vertical-align: top;"><ul><li>Swagger UI: on in every profile</li><li>The contract is public and the API has no login: the page shows nothing secret.</li><li>A real deployment turns it off or protects it.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Security headers</li></ul></td><td style="vertical-align: top;"><ul><li>Spring Security only for its headers</li></ul></td><td style="vertical-align: top;"><ul><li>Security headers: not set</li><li>They come with a security layer, and the spec asks for none.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Authentication</li></ul></td><td style="vertical-align: top;"><ul><li>A login, or ids hard to guess</li></ul></td><td style="vertical-align: top;"><ul><li>Authentication: none</li><li>The spec does not ask for it. A real API needs it: without it, anyone can read a user by id.</li></ul></td></tr>
</table>

## Rules of the spec

<table>
<tr><th>Technical choice</th><th>Rejected option</th><th>Reasons and secondary choices</th></tr>
<tr><td style="vertical-align: top;"><ul><li>400 / 422</li></ul></td><td style="vertical-align: top;"><ul><li>400 for both</li></ul></td><td style="vertical-align: top;"><ul><li>400 or 422: a badly written request gives 400, a refused user gives 422</li><li>The client knows if it must fix its request or if the user is refused.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Adult</li></ul></td><td style="vertical-align: top;"><ul><li>The date of the server</li></ul></td><td style="vertical-align: top;"><ul><li>Adult: 18 years or more on the date of Paris</li><li>The same date whatever the time zone of the server.</li><li>Limit: overseas France can be up to 11 hours away from Paris (KISS).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>29 February</li></ul></td><td style="vertical-align: top;"><ul><li>Adult on 1 March</li></ul></td><td style="vertical-align: top;"><ul><li>Born on 29 February: adult on 28 February</li><li>Java <code>plusYears</code> takes the last valid day of the month (<a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/LocalDate.html#plusYears(long)">LocalDate.plusYears</a>). A test shows it.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li><code>@Past</code></li></ul></td><td style="vertical-align: top;"><ul><li>A check in the service</li></ul></td><td style="vertical-align: top;"><ul><li>Birthdate in the future: 400 (<code>@Past</code>)</li><li>Fail fast, with no code.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Residence</li></ul></td><td style="vertical-align: top;"><ul><li>The nationality</li><li><code>FR</code> only</li></ul></td><td style="vertical-align: top;"><ul><li>French resident: the country of residence is France, <code>FR</code> or an inhabited overseas territory</li><li>The spec says residents, not citizens.</li><li>The overseas territories are France (<a href="https://www.insee.fr/fr/information/8740222">INSEE list of French overseas territories</a>); TF has no residents.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>E.164</li></ul></td><td style="vertical-align: top;"><ul><li>The French national format</li><li>libphonenumber</li></ul></td><td style="vertical-align: top;"><ul><li>Phone number: E.164, with or without dots between the digits</li><li>An international standard, with no extra library (ITU-T E.164).</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Gender enum</li></ul></td><td style="vertical-align: top;"><ul><li>Free text</li><li>ISO/IEC 5218 codes</li></ul></td><td style="vertical-align: top;"><ul><li>Gender: <code>MALE</code>, <code>FEMALE</code> or <code>OTHER</code>, in upper case, stored as text</li><li>A closed list gives a clear 400 and clean data.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>ISO 3166</li></ul></td><td style="vertical-align: top;"><ul><li>A pattern with two letters</li></ul></td><td style="vertical-align: top;"><ul><li>Country: checked against the real ISO list</li><li>A pattern accepts codes that do not exist, like <code>XX</code>.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>Normalization</li></ul></td><td style="vertical-align: top;"><ul><li>Refuse <code>fr</code> or the dots with 400</li></ul></td><td style="vertical-align: top;"><ul><li>Normalization: the service stores one form (<code>fr</code> becomes <code>FR</code>, no dots in the phone number, name trimmed)</li><li>Tolerant with the input, strict with the data.</li></ul></td></tr>
<tr><td style="vertical-align: top;"><ul><li>User name</li></ul></td><td style="vertical-align: top;"><ul><li>A unique name (409)</li></ul></td><td style="vertical-align: top;"><ul><li>User name: two users can have the same name</li><li>YAGNI: the PDF does not ask for it.</li></ul></td></tr>
</table>
