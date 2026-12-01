package fr.nguignard.users;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ExtendWith(OutputCaptureExtension.class)
class SwaggerUiTest {

	private static final String CONTRACT_URL = "/openapi/users-api.yaml";

	@Autowired
	private RestTestClient client;

	@Test
	void swaggerUi_shouldReturn200_whenAppIsRunning() {
		var response = client.get().uri("/swagger-ui/index.html").exchange().returnResult(String.class);

		assertThat(response.getStatus()).isEqualTo(HttpStatus.OK);
	}

	@Test
	void swaggerUi_shouldShowOurContract_whenPageReadsItsConfig() {
		var config = client.get().uri("/v3/api-docs/swagger-config").exchange().returnResult(String.class);
		var contract = client.get().uri(CONTRACT_URL).exchange().returnResult(String.class);

		assertThat((String) JsonPath.read(config.getResponseBody(), "$.url")).isEqualTo(CONTRACT_URL);
		assertThat(contract.getStatus()).isEqualTo(HttpStatus.OK);
		assertThat(contract.getResponseBody()).startsWith("openapi:");
	}

	@Test
	void apiDocs_shouldReturn404_whenContractComesFromOurFile() {
		var response = client.get().uri("/v3/api-docs").exchange().returnResult(String.class);

		assertThat(response.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	void swaggerConfig_shouldWriteNoCallLogLine_whenThePageAsksForIt(CapturedOutput output) {
		client.get().uri("/v3/api-docs/swagger-config").exchange().returnResult(String.class);

		assertThat(output.getOut()).doesNotContain("CallLoggingAspect");
	}
}
