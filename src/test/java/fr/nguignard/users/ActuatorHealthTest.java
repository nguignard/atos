package fr.nguignard.users;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class ActuatorHealthTest {

	@Autowired
	private RestTestClient client;

	@Test
	void health_shouldReturnUp_whenAppIsRunning() {
		var response = client.get().uri("/actuator/health").exchange().returnResult(String.class);

		assertThat(response.getStatus()).isEqualTo(HttpStatus.OK);
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.status")).isEqualTo("UP");
	}
}
