package fr.nguignard.users;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("dev")
// Its own database: the other Spring tests share "users", where the dev changesets would run late, after NOT NULL.
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:h2-console-dev")
class H2ConsoleDevProfileTest {

	@Autowired
	private RestTestClient client;

	@Test
	void h2Console_shouldOpen_whenProfileIsDev() {
		var response = client.get().uri("/h2-console/").exchange().returnResult(String.class);

		assertThat(response.getStatus()).isEqualTo(HttpStatus.OK);
		assertThat(response.getResponseBody()).contains("H2 Console");
	}
}
