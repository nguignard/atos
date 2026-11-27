# Technical choices

Each row is one topic.
The reason gives the risk we avoid or the gain we get, in one short sentence.

## Versions

<table>
<tr><th>Topic</th><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: middle;"><b>Java</b></td><td  style="vertical-align: top;"><ul><li>Java 25 (LTS)</li></ul></td><td  style="vertical-align: top;"><ul><li>Java 21</li></ul></td><td  style="vertical-align: top;"><ul><li>Java 25 will be used for its features and its security fixes: it is the latest long-term support version.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Spring Boot</b></td><td  style="vertical-align: top;"><ul><li>Spring Boot 4.2, the latest stable version</li></ul></td><td  style="vertical-align: top;"><ul><li>Stay on Spring Boot 3.5 and patch the versions in the pom</li></ul></td><td  style="vertical-align: top;"><ul><li>A supported version keeps getting security fixes. Spring Boot 3.5 gets none for free any more.</li></ul></td></tr>
</table>

## Database

<table>
<tr><th>Topic</th><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: middle;"><b>H2</b></td><td  style="vertical-align: top;"><ul><li>H2, in memory</li><li>The H2 console only in the <code>dev</code> profile</li></ul></td><td  style="vertical-align: top;"><ul><li>PostgreSQL in Docker</li><li>The console always on</li></ul></td><td  style="vertical-align: top;"><ul><li>Nothing to install for the reader, as the spec asks.</li><li>Security by default: the console gives full access to the data.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Liquibase</b></td><td  style="vertical-align: top;"><ul><li>Liquibase makes the schema, Hibernate only checks it</li><li>Changelogs in YAML</li></ul></td><td  style="vertical-align: top;"><ul><li>Hibernate creates the tables</li><li>XML or SQL</li></ul></td><td  style="vertical-align: top;"><ul><li>The schema is versioned and the same everywhere. The app fails fast if the entities do not match.</li><li>Short and easy to read.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>JPA</b></td><td  style="vertical-align: top;"><ul><li><code>open-in-view</code> off</li></ul></td><td  style="vertical-align: top;"><ul><li>The Spring Boot default (on)</li></ul></td><td  style="vertical-align: top;"><ul><li>The service does all the database work: the controller cannot start hidden SQL queries (lazy loading) after the transaction.</li></ul></td></tr>
</table>

## API

<table>
<tr><th>Topic</th><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: middle;"><b>Contract</b></td><td  style="vertical-align: top;"><ul><li>Contract first: the OpenAPI file is the source</li></ul></td><td  style="vertical-align: top;"><ul><li>Code first</li></ul></td><td  style="vertical-align: top;"><ul><li>An OpenAPI contract is fast to read, and it can generate the code of the server and of the clients, and a live documentation. Single source of truth: the build fails if the code drifts from the contract.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Errors</b></td><td  style="vertical-align: top;"><ul><li>The Problem Details format (RFC 9457)</li><li>No <code>type</code> and no <code>instance</code>, as Spring 7 does</li><li>Messages in English, with a fixed locale</li></ul></td><td  style="vertical-align: top;"><ul><li>A home-made error format</li><li>Fill them in the error handler</li><li>The language of the machine</li></ul></td><td  style="vertical-align: top;"><ul><li>A standard that clients and tools know.</li><li>KISS: the RFC makes them optional, and they tell the client nothing new.</li><li>The same answer on every machine.</li></ul></td></tr>
</table>

## Rules of the spec

<table>
<tr><th>Topic</th><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: middle;"><b>400 or 422</b></td><td  style="vertical-align: top;"><ul><li>A badly written request gives 400. A refused user gives 422</li></ul></td><td  style="vertical-align: top;"><ul><li>400 for both</li></ul></td><td  style="vertical-align: top;"><ul><li>The client knows if it must fix its request or if the user is refused.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Adult</b></td><td  style="vertical-align: top;"><ul><li>18 years or more on the date of Paris, with a <code>Clock</code> given to the service</li><li>A birthdate in the future gives 400 (<code>@Past</code>)</li></ul></td><td  style="vertical-align: top;"><ul><li><code>LocalDate.now()</code> in the service</li><li>A check in the service</li></ul></td><td  style="vertical-align: top;"><ul><li>Right for France whatever the time zone of the server, and testable.</li><li>Fail fast, with no code.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>French resident</b></td><td  style="vertical-align: top;"><ul><li>The country of residence is France (<code>FR</code>)</li><li>The country is checked against the real ISO list</li></ul></td><td  style="vertical-align: top;"><ul><li>The nationality</li><li>A pattern with two letters</li></ul></td><td  style="vertical-align: top;"><ul><li>The spec says residents, not citizens.</li><li>A pattern accepts codes that do not exist, like <code>XX</code>.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>One form in the database</b></td><td  style="vertical-align: top;"><ul><li><code>fr</code> becomes <code>FR</code></li><li>Dots are removed from the phone number (E.164)</li></ul></td><td  style="vertical-align: top;"><ul><li>Refuse <code>fr</code> with 400</li><li>Refuse the dots with 400</li></ul></td><td  style="vertical-align: top;"><ul><li>Tolerant with the input, strict with the data.</li><li>Same idea: one clean form in the database.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>User name</b></td><td  style="vertical-align: top;"><ul><li>Two users can have the same name</li></ul></td><td  style="vertical-align: top;"><ul><li>A unique name (409)</li></ul></td><td  style="vertical-align: top;"><ul><li>YAGNI: the PDF does not ask for it.</li></ul></td></tr>
</table>

## Code

<table>
<tr><th>Topic</th><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: middle;"><b>Mapping</b></td><td  style="vertical-align: top;"><ul><li>MapStruct</li></ul></td><td  style="vertical-align: top;"><ul><li>Mapping written by hand</li></ul></td><td  style="vertical-align: top;"><ul><li>Fail fast: the build fails if a field is not mapped.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Entity</b></td><td  style="vertical-align: top;"><ul><li>The service gives back the entity</li><li>Bean Validation annotations on the entity</li></ul></td><td  style="vertical-align: top;"><ul><li>A record of the application layer</li><li>Checks in the constructor</li></ul></td><td  style="vertical-align: top;"><ul><li>YAGNI: the mapper already keeps the entity out of the API.</li><li>One place for the rules: bad data cannot reach the database.</li></ul></td></tr>
</table>

## Build, tests and CI

<table>
<tr><th>Topic</th><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: middle;"><b>Build</b></td><td  style="vertical-align: top;"><ul><li>Maven, with the wrapper</li><li>The build shows the deprecated code we use</li></ul></td><td  style="vertical-align: top;"><ul><li>Gradle</li><li>Only the warnings of the IDE</li></ul></td><td  style="vertical-align: top;"><ul><li>Most Java developers know it, and the version is the same everywhere.</li><li>We fix deprecated code early, before an upgrade breaks it.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Tests</b></td><td  style="vertical-align: top;"><ul><li><code>RestTestClient</code> for the tests over HTTP</li><li><code>jsonPath</code> for the JSON bodies, no JSONassert</li></ul></td><td  style="vertical-align: top;"><ul><li><code>TestRestTemplate</code></li><li><code>content().json(..., STRICT)</code></li></ul></td><td  style="vertical-align: top;"><ul><li><code>TestRestTemplate</code> will be removed.</li><li>One library less (it brought a CVE), and the same strict check.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>CI and coverage</b></td><td  style="vertical-align: top;"><ul><li>GitHub Actions</li><li>JaCoCo, report only</li></ul></td><td  style="vertical-align: top;"><ul><li>GitLab CI</li><li>A coverage limit that blocks the build</li></ul></td><td  style="vertical-align: top;"><ul><li>Fast feedback on each push, next to the code.</li><li>Coverage is a guide, not a goal.</li></ul></td></tr>
</table>

## Security

<table>
<tr><th>Topic</th><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: middle;"><b>Check</b></td><td  style="vertical-align: top;"><ul><li>We check the dependencies with OSV.dev, NVD and the alerts of the IDE. Last check: 2026-11-27</li></ul></td><td  style="vertical-align: top;"><ul><li>One source only</li></ul></td><td  style="vertical-align: top;"><ul><li>One source can be late. The date says when the check was true.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Fixed</b></td><td  style="vertical-align: top;"><ul><li>Tomcat 11.0.29, set in the pom</li></ul></td><td  style="vertical-align: top;"><ul><li>The Tomcat of Spring Boot 4.2.0</li></ul></td><td  style="vertical-align: top;"><ul><li>Tomcat faces the network: its holes are closed now.</li></ul></td></tr>
<tr><td  style="vertical-align: middle;"><b>Kept</b></td><td  style="vertical-align: top;"><ul><li>Tomcat CVE-2026-133325</li><li>Jackson CVE-2026-110879</li><li>Hibernate Validator CVE-2026-93879</li></ul></td><td  style="vertical-align: top;"><ul><li>Wait for a fix (none exists yet)</li><li>Wait for a fix (none exists yet)</li><li>Wait for a fix (none exists yet)</li></ul></td><td  style="vertical-align: top;"><ul><li>Not used here: no Tomcat cluster.</li><li>Not used here: the JSON never carries a class name.</li><li>Not used here: our messages are fixed texts.</li></ul></td></tr>
</table>
