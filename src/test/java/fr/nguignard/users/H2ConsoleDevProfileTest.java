package fr.nguignard.users;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
// Its own database: the other Spring tests share "users", where the dev changesets would run late, after NOT NULL.
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:h2-console-dev")
class H2ConsoleDevProfileTest {

	@Autowired
	private TestRestTemplate restTemplate;

	@Test
	void consoleIsOnWithDevProfile() {
		var response = restTemplate.getForEntity("/h2-console/", String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).contains("H2 Console");
	}
}
