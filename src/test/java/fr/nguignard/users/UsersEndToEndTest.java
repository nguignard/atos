package fr.nguignard.users;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import com.jayway.jsonpath.JsonPath;
import fr.nguignard.users.domain.User;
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
	void registerUser_shouldReturn201AndSaveTheTrimmedName_whenNameHasSpacesAround() {
		var response = register("""
				{"userName": "  alice  ", "birthdate": "2000-01-31", "country": "FR"}
				""");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.CREATED);
		Integer id = JsonPath.read(response.getResponseBody(), "$.id");
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.userName")).isEqualTo("alice");
		assertThat(response.getResponseHeaders().getLocation()).hasToString("/api/users/" + id);
		assertThat(userRepository.findAll()).extracting(User::getUserName).containsExactly("alice");
	}

	@Test
	void registerUser_shouldReturn201_whenNameIsTakenWithAnotherCase() {
		register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
				""");

		var response = register("""
				{"userName": "Alice", "birthdate": "2000-01-31", "country": "FR"}
				""");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.CREATED);
		assertThat(userRepository.findAll()).extracting(User::getUserName).containsExactlyInAnyOrder("alice", "Alice");
	}

	@Test
	void registerUser_shouldReturn400WithTheFieldInError_whenNameIsBlank() {
		var response = register("""
				{"userName": "   ", "birthdate": "2000-01-31", "country": "FR"}
				""");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(response.getResponseHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.errors[0].field")).isEqualTo("userName");
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.errors[0].message")).isEqualTo("must not be blank");
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void getUser_shouldReturnTheRegisteredUser_whenCalledOnTheLocation() {
		var created = register("""
				{"userName": "  alice  ", "birthdate": "2000-01-31", "country": "FR"}
				""");

		var response = getTheLocationOf(created);

		assertThat(response.getStatus()).isEqualTo(HttpStatus.OK);
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.userName")).isEqualTo("alice");
	}

	@Test
	void registerUser_shouldKeepBirthdateAndCountry_whenBothAreGiven() {
		var created = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
				""");

		var response = getTheLocationOf(created);

		assertThat(created.getStatus()).isEqualTo(HttpStatus.CREATED);
		assertThat((String) JsonPath.read(created.getResponseBody(), "$.birthdate")).isEqualTo("2000-01-31");
		assertThat((String) JsonPath.read(created.getResponseBody(), "$.country")).isEqualTo("FR");
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.birthdate")).isEqualTo("2000-01-31");
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.country")).isEqualTo("FR");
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
	void registerUser_shouldSaveTheCountryInUpperCase_whenItIsGivenInLowerCase() {
		var created = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "fr"}
				""");

		var response = getTheLocationOf(created);

		assertThat(created.getStatus()).isEqualTo(HttpStatus.CREATED);
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.country")).isEqualTo("FR");
	}

	@Test
	void registerUser_shouldKeepPhoneNumberAndGender_whenBothAreGiven() {
		var created = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "FR", "phoneNumber": "+33612345678", "gender": "FEMALE"}
				""");

		var response = getTheLocationOf(created);

		assertThat(created.getStatus()).isEqualTo(HttpStatus.CREATED);
		assertThat((String) JsonPath.read(created.getResponseBody(), "$.phoneNumber")).isEqualTo("+33612345678");
		assertThat((String) JsonPath.read(created.getResponseBody(), "$.gender")).isEqualTo("FEMALE");
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.phoneNumber")).isEqualTo("+33612345678");
		assertThat((String) JsonPath.read(response.getResponseBody(), "$.gender")).isEqualTo("FEMALE");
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
		register("""
				{"userName": "zoe", "birthdate": "1999-12-24", "country": "FR", "phoneNumber": "+33698765432"}
				""");

		var lines = logFileLines();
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
