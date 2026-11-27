# Technical choices

Each row is one decision.
We add a row when we make a decision.

## Database

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: top;">H2 database, in memory</td><td  style="vertical-align: top;">PostgreSQL in Docker</td><td  style="vertical-align: top;">The spec asks for an embedded database. H2 is simpler: nothing to install. In a real project, we would test with PostgreSQL in Testcontainers, and run PostgreSQL and the app in Docker.</td></tr>
<tr><td  style="vertical-align: top;">Liquibase for the schema</td><td  style="vertical-align: top;">Hibernate creates the tables</td><td  style="vertical-align: top;">The schema lives in versioned files. Hibernate only checks it.</td></tr>
<tr><td  style="vertical-align: top;">Liquibase changelog in YAML</td><td  style="vertical-align: top;">XML or SQL</td><td  style="vertical-align: top;">YAML is short and easy to read.</td></tr>
<tr><td  style="vertical-align: top;"><code>open-in-view</code> off</td><td  style="vertical-align: top;">The Spring Boot default (on)</td><td  style="vertical-align: top;">The web layer cannot run hidden SQL queries.</td></tr>
<tr><td  style="vertical-align: top;">H2 console only in the <code>dev</code> profile</td><td  style="vertical-align: top;">Console always on</td><td  style="vertical-align: top;">The console gives full access to the database.</td></tr>
<tr><td  style="vertical-align: top;">Demo users only in the <code>dev</code> profile</td><td  style="vertical-align: top;">Demo users in every run</td><td  style="vertical-align: top;">Liquibase runs a changeset with the <code>dev</code> context only in <code>dev</code>.</td></tr>
<tr><td  style="vertical-align: top;">Two users can have the same name</td><td  style="vertical-align: top;">A unique name (409)</td><td  style="vertical-align: top;">The PDF does not ask for it.</td></tr>
</table>

## API

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: top;">Contract first: the OpenAPI file is the source</td><td  style="vertical-align: top;">Code first</td><td  style="vertical-align: top;">The code is generated from the contract, so it cannot drift.</td></tr>
<tr><td  style="vertical-align: top;">Errors in the Problem Details format (RFC 9457)</td><td  style="vertical-align: top;">A home-made error format</td><td  style="vertical-align: top;">It is a standard, and Spring supports it.</td></tr>
<tr><td  style="vertical-align: top;">Errors without <code>type</code> and <code>instance</code>, as Spring 7 does</td><td  style="vertical-align: top;">Fill them in the error handler</td><td  style="vertical-align: top;">The RFC makes them optional. No <code>type</code> means <code>about:blank</code>. The client already knows the URL it called.</td></tr>
<tr><td  style="vertical-align: top;">No check of the responses at run time</td><td  style="vertical-align: top;">A library that checks each response</td><td  style="vertical-align: top;">The response class is generated, and the tests check the bodies.</td></tr>
<tr><td  style="vertical-align: top;">Error messages in English, with a fixed locale</td><td  style="vertical-align: top;">The language of the machine</td><td  style="vertical-align: top;">The answer is the same on every machine.</td></tr>
<tr><td  style="vertical-align: top;">A birthdate in the future gives 400 (<code>@Past</code> in the contract)</td><td  style="vertical-align: top;">A check in the service, with the clock of Paris</td><td  style="vertical-align: top;">It is a wrong input, like a bad format. <code>@Past</code> uses the clock of the machine: it only matters around midnight, and a user born that day is a minor: 422 anyway.</td></tr>
<tr><td  style="vertical-align: top;">The country is checked against the real ISO list (<code>@CountryCode</code>)</td><td  style="vertical-align: top;">A pattern with two letters</td><td  style="vertical-align: top;">A pattern accepts <code>XX</code>. Java already has the list (<code>Locale.getISOCountries()</code>).</td></tr>
</table>

## Code

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: top;">Java 25</td><td  style="vertical-align: top;">Java 21</td><td  style="vertical-align: top;">Java 25 is the latest LTS version, supported until 2030 at least. Spring Boot 4.2 supports it.</td></tr>
<tr><td  style="vertical-align: top;">Spring Boot 4.2.0, the last stable version</td><td  style="vertical-align: top;">Spring Boot 3.5, with newer versions set in the pom</td><td  style="vertical-align: top;">Spring Boot 3.5 has no free support since June 2026. Its Tomcat, Jackson and Spring versions have known CVEs.</td></tr>
<tr><td  style="vertical-align: top;">MapStruct for the mapping</td><td  style="vertical-align: top;">Mapping written by hand</td><td  style="vertical-align: top;">The build fails when a field is not mapped.</td></tr>
<tr><td  style="vertical-align: top;">A <code>Clock</code> bean, in the zone of Paris, given to the service</td><td  style="vertical-align: top;"><code>LocalDate.now()</code> in the service</td><td  style="vertical-align: top;">The age depends on the date in France, not on the machine. A test can fix the date.</td></tr>
<tr><td  style="vertical-align: top;">A minor gives 422, checked in the service</td><td  style="vertical-align: top;">400, with a check in the contract</td><td  style="vertical-align: top;">The input is well formed. A business rule refuses it. The rule needs the clock.</td></tr>
<tr><td  style="vertical-align: top;">A French resident is a user whose country of residence is France (<code>FR</code>)</td><td  style="vertical-align: top;">The nationality</td><td  style="vertical-align: top;">The spec says "French residents". It asks for a country of residence, not a nationality.</td></tr>
<tr><td  style="vertical-align: top;">The country is saved in upper case: <code>fr</code> becomes <code>FR</code></td><td  style="vertical-align: top;">Refuse <code>fr</code> with 400</td><td  style="vertical-align: top;">The code is clear. The app stores one form only.</td></tr>
<tr><td  style="vertical-align: top;">The phone number is saved without dots: <code>+33.6.12.34.56.78</code> becomes <code>+33612345678</code></td><td  style="vertical-align: top;">Refuse the dots with 400</td><td  style="vertical-align: top;">People often write the dots. The app stores one form only: E.164.</td></tr>
<tr><td  style="vertical-align: top;">The service gives back the entity</td><td  style="vertical-align: top;">A record of the application layer</td><td  style="vertical-align: top;">A record would be better: the web layer would not see the entity. But YAGNI: the mapper already keeps the entity out of the API. We change it when a real need comes.</td></tr>
<tr><td  style="vertical-align: top;">Bean Validation annotations on the entity</td><td  style="vertical-align: top;">Checks in the constructor</td><td  style="vertical-align: top;">The usual way with JPA. Hibernate checks before it writes.</td></tr>
</table>

## Build, tests and CI

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: top;">Maven, with the wrapper</td><td  style="vertical-align: top;">Gradle</td><td  style="vertical-align: top;">Most Java developers know Maven. <code>mvnw</code> fixes its version.</td></tr>
<tr><td  style="vertical-align: top;">GitHub Actions for the CI</td><td  style="vertical-align: top;">GitLab CI</td><td  style="vertical-align: top;">The CI runs next to the code, with no extra account.</td></tr>
<tr><td  style="vertical-align: top;">JaCoCo, report only</td><td  style="vertical-align: top;">A coverage limit that blocks the build</td><td  style="vertical-align: top;">Little code for now. The report shows the real numbers.</td></tr>
<tr><td  style="vertical-align: top;"><code>RestTestClient</code> for the tests over HTTP</td><td  style="vertical-align: top;"><code>TestRestTemplate</code></td><td  style="vertical-align: top;"><code>TestRestTemplate</code> is deprecated in Spring Boot 4.2.</td></tr>
<tr><td  style="vertical-align: top;">The build shows the deprecated code we use</td><td  style="vertical-align: top;">Only the warnings of the IDE</td><td  style="vertical-align: top;">The IDE shows them only in the open files. The build shows all of them.</td></tr>
</table>

## Security

<table>
<tr><th>Choice</th><th>Option we rejected</th><th>Reason</th></tr>
<tr><td  style="vertical-align: top;">We check the dependencies with OSV.dev, NVD (last 30 days) and the alerts of the IDE. Last check: 2026-11-27</td><td  style="vertical-align: top;">One source only</td><td  style="vertical-align: top;">One source can be late. OSV did not know the Tomcat CVEs of 2026-11-19 yet. NVD did.</td></tr>
<tr><td  style="vertical-align: top;">Tomcat 11.0.29, set in the pom</td><td  style="vertical-align: top;">Tomcat 11.0.27, from Spring Boot 4.2.0</td><td  style="vertical-align: top;">11.0.27 has 9 CVEs published on 2026-11-19. We remove this line when Spring Boot gives 11.0.29 or later.</td></tr>
<tr><td  style="vertical-align: top;">Three new CVEs are kept: Tomcat CVE-2026-133325, Jackson CVE-2026-110879, Hibernate Validator CVE-2026-93879</td><td  style="vertical-align: top;">Wait before the release</td><td  style="vertical-align: top;">No fixed version exists yet. They do not touch this API: no Tomcat cluster, no polymorphic JSON types, no user data in the validation messages.</td></tr>
<tr><td  style="vertical-align: top;">The tests check the JSON with <code>jsonPath</code> only. JSONassert is removed</td><td  style="vertical-align: top;"><code>content().json(..., STRICT)</code>, with JSONassert or JsonUnit</td><td  style="vertical-align: top;">JSONassert brings android-json, which has a CVE (CVE-2026-110974). The tests already use <code>jsonPath</code>. <code>$.length()</code> still checks that no field is missing or added.</td></tr>
</table>
