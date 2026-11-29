package fr.nguignard.users;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import com.jayway.jsonpath.JsonPath;
import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ExtendWith(OutputCaptureExtension.class)
class UsersEndToEndTest {

	private static final Pattern TRACE_ID = Pattern.compile("\\b[0-9a-f]{32}\\b");

	private static final Path LOG_FILE = Path.of("logs", "users-api.log");

	@Autowired
	private RestTestClient client;

	@Autowired
	private UserRepository userRepository;

	@BeforeEach
	void emptyTheDatabase() {
		userRepository.deleteAll();
	}

	@Test
	void getUser_shouldReturnTheRegisteredUserWithAllItsFields_whenCalledOnTheLocation() {
		var created = register("""
				{"userName": "  alice  ", "birthdate": "2000-01-31", "country": "fr", "phoneNumber": "+33.6.12.34.56.78", "gender": "FEMALE"}
				""");

		var response = getTheLocationOf(created);

		assertThat(response.getStatus()).isEqualTo(HttpStatus.OK);
		var user = JsonPath.parse(response.getResponseBody());
		assertThat(List.of(user.read("$.userName"), user.read("$.birthdate"), user.read("$.country"), user.read("$.phoneNumber"), user.read("$.gender")))
				.containsExactly("alice", "2000-01-31", "FR", "+33612345678", "FEMALE");
	}

	@Test
	void registerUser_shouldReturn422AndSaveNothing_whenUserIsMinor() {
		var response = register("""
				{"userName": "alice", "birthdate": "2020-01-31", "country": "FR"}
				""");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.detail")).isEqualTo("User must be an adult");
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void registerUser_shouldReturn422AndSaveNothing_whenUserDoesNotLiveInFrance() {
		var response = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "DE"}
				""");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.detail")).isEqualTo("User must live in France");
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void getUser_shouldTagBothLogLinesOfTheCallWithTheSameTraceId_whenTheUserIsUnknown(CapturedOutput output) {
		client.get().uri("/api/users/999999").exchange();

		var traceIds = output.getOut().lines()
				.filter(line -> line.contains("GET /api/users/{id}"))
				.map(UsersEndToEndTest::traceIdOf)
				.toList();
		assertThat(traceIds).hasSize(2).doesNotContainNull();
		assertThat(traceIds.getFirst()).isEqualTo(traceIds.getLast());
	}

	@Test
	void registerUser_shouldWriteAJsonLineWithItsTraceIdAndNoPersonalData_whenTheCallIsLogged() throws IOException {
		var linesBefore = logFileLines().size();

		register("""
				{"userName": "zoe", "birthdate": "1999-12-24", "country": "FR", "phoneNumber": "+33698765432"}
				""");

		var lines = logFileLines().stream().skip(linesBefore).toList();
		assertThat(lines).anySatisfy(line -> {
			assertThat((String) JsonPath.read(line, "$.message")).startsWith("POST /api/users -> 201");
			assertThat((String) JsonPath.read(line, "$.traceId")).matches("[0-9a-f]{32}");
		});
		assertThat(lines).noneMatch(line -> line.contains("zoe") || line.contains("1999-12-24") || line.contains("+33698765432"));
	}

	private static List<String> logFileLines() throws IOException {
		return Files.exists(LOG_FILE) ? Files.readAllLines(LOG_FILE) : List.of();
	}

	private static String traceIdOf(String line) {
		var matcher = TRACE_ID.matcher(line);
		return matcher.find() ? matcher.group() : null;
	}

	private EntityExchangeResult<String> register(String json) {
		return client.post().uri("/api/users").contentType(MediaType.APPLICATION_JSON).body(json)
				.exchange().returnResult(String.class);
	}

	private EntityExchangeResult<String> getTheLocationOf(EntityExchangeResult<String> created) {
		var location = Objects.requireNonNull(created.getResponseHeaders().getLocation(), "no Location header");
		return client.get().uri(location.toString()).exchange().returnResult(String.class);
	}
}
