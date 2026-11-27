package fr.nguignard.users;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class H2ConsoleTest {

	@Autowired
	private RestTestClient client;

	@Test
	void h2Console_shouldReturn404_whenProfileIsDefault() {
		var response = client.get().uri("/h2-console/").exchange().returnResult(String.class);

		assertThat(response.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
	}
}
