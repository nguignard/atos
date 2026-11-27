# Technical choices

Each row is one decision.
We add a row when we make a decision.

## Database

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td valign="top">H2 database, in memory</td><td valign="top">PostgreSQL in Docker</td><td valign="top">The spec asks for an embedded database. Nothing to install.</td></tr>
<tr><td valign="top">Liquibase for the schema</td><td valign="top">Hibernate creates the tables</td><td valign="top">The schema lives in versioned files. Hibernate only checks it.</td></tr>
<tr><td valign="top">Liquibase changelog in YAML</td><td valign="top">XML or SQL</td><td valign="top">YAML is short and easy to read.</td></tr>
<tr><td valign="top"><code>open-in-view</code> off</td><td valign="top">The Spring Boot default (on)</td><td valign="top">The web layer cannot run hidden SQL queries.</td></tr>
<tr><td valign="top">H2 console only in the <code>dev</code> profile</td><td valign="top">Console always on</td><td valign="top">The console gives full access to the database.</td></tr>
<tr><td valign="top">Demo users only in the <code>dev</code> profile</td><td valign="top">Demo users in every run</td><td valign="top">Liquibase runs a changeset with the <code>dev</code> context only in <code>dev</code>.</td></tr>
<tr><td valign="top">A lower-case copy of the name (<code>user_name_key</code>), unique</td><td valign="top">A unique index on <code>LOWER(user_name)</code></td><td valign="top">H2 has no index on an expression like <code>LOWER(...)</code>.</td></tr>
</table>

## API

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td valign="top">Contract first: the OpenAPI file is the source</td><td valign="top">Code first</td><td valign="top">The code is generated from the contract, so it cannot drift.</td></tr>
<tr><td valign="top">Errors in the Problem Details format (RFC 9457)</td><td valign="top">A home-made error format</td><td valign="top">It is a standard, and Spring supports it.</td></tr>
<tr><td valign="top">No check of the responses at run time</td><td valign="top">A library that checks each response</td><td valign="top">The response class is generated, and the tests check the bodies.</td></tr>
<tr><td valign="top">Error messages in English, with a fixed locale</td><td valign="top">The language of the machine</td><td valign="top">The answer is the same on every machine.</td></tr>
<tr><td valign="top">A birthdate in the future gives 400 (<code>@Past</code> in the contract)</td><td valign="top">A check in the service, with the clock of Paris</td><td valign="top">It is a wrong input, like a bad format. <code>@Past</code> uses the clock of the machine: it only matters around midnight, and a user born that day is a minor: 422 anyway.</td></tr>
<tr><td valign="top">The country is checked against the real ISO list (<code>@CountryCode</code>)</td><td valign="top">A pattern with two letters</td><td valign="top">A pattern accepts <code>XX</code>. Java already has the list (<code>Locale.getISOCountries()</code>).</td></tr>
</table>

## Code

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td valign="top">Java 21</td><td valign="top">Java 17</td><td valign="top">The latest LTS version. Spring Boot 3.5 supports it.</td></tr>
<tr><td valign="top">Spring Boot 3.5.16, set by hand</td><td valign="top">Spring Boot 4.2.0</td><td valign="top">The project stays on 3.5.x, with the 3.5.x starter names.</td></tr>
<tr><td valign="top">MapStruct for the mapping</td><td valign="top">Mapping written by hand</td><td valign="top">The build fails when a field is not mapped.</td></tr>
<tr><td valign="top">A <code>Clock</code> bean, in the zone of Paris, given to the service</td><td valign="top"><code>LocalDate.now()</code> in the service</td><td valign="top">The age depends on the date in France, not on the machine. A test can fix the date.</td></tr>
<tr><td valign="top">A minor gives 422, checked in the service</td><td valign="top">400, with a check in the contract</td><td valign="top">The input is well formed. A business rule refuses it. The rule needs the clock.</td></tr>
<tr><td valign="top">A French resident is a user whose country of residence is France (<code>FR</code>)</td><td valign="top">The nationality</td><td valign="top">The spec says "French residents". It asks for a country of residence, not a nationality.</td></tr>
<tr><td valign="top">The country is saved in upper case: <code>fr</code> becomes <code>FR</code></td><td valign="top">Refuse <code>fr</code> with 400</td><td valign="top">The code is clear. The app stores one form only.</td></tr>
<tr><td valign="top">The service gives back the entity</td><td valign="top">A record of the application layer</td><td valign="top">A record would be better: the web layer would not see the entity. But YAGNI: the mapper already keeps the entity out of the API. We change it when a real need comes.</td></tr>
<tr><td valign="top">Bean Validation annotations on the entity</td><td valign="top">Checks in the constructor</td><td valign="top">The usual way with JPA. Hibernate checks before it writes.</td></tr>
</table>

## Build, tests and CI

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td valign="top">Maven, with the wrapper</td><td valign="top">Gradle</td><td valign="top">Most Java developers know Maven. <code>mvnw</code> fixes its version.</td></tr>
<tr><td valign="top">GitHub Actions for the CI</td><td valign="top">GitLab CI</td><td valign="top">The CI runs next to the code, with no extra account.</td></tr>
<tr><td valign="top">JaCoCo, report only</td><td valign="top">A coverage limit that blocks the build</td><td valign="top">Little code for now. The report shows the real numbers.</td></tr>
</table>
