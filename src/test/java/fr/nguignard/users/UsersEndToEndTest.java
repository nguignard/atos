package fr.nguignard.users;

import com.jayway.jsonpath.JsonPath;
import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UsersEndToEndTest {

	@Autowired
	private TestRestTemplate restTemplate;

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

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		Integer id = JsonPath.read(response.getBody(), "$.id");
		assertThat((String) JsonPath.read(response.getBody(), "$.userName")).isEqualTo("alice");
		assertThat(response.getHeaders().getLocation()).hasToString("/api/users/" + id);
		assertThat(userRepository.findAll()).extracting(User::getUserName).containsExactly("alice");
	}

	@Test
	void registerUser_shouldReturn409_whenNameIsTakenWithAnotherCase() {
		register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
				""");

		var response = register("""
				{"userName": "Alice", "birthdate": "2000-01-31", "country": "FR"}
				""");

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat((String) JsonPath.read(response.getBody(), "$.detail")).isEqualTo("User name is already taken");
		assertThat(userRepository.count()).isEqualTo(1);
	}

	@Test
	void registerUser_shouldReturn400WithTheFieldInError_whenNameIsBlank() {
		var response = register("""
				{"userName": "   ", "birthdate": "2000-01-31", "country": "FR"}
				""");

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat((String) JsonPath.read(response.getBody(), "$.errors[0].field")).isEqualTo("userName");
		assertThat((String) JsonPath.read(response.getBody(), "$.errors[0].message")).isEqualTo("must not be blank");
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void getUser_shouldReturnTheRegisteredUser_whenCalledOnTheLocation() {
		var location = register("""
				{"userName": "  alice  ", "birthdate": "2000-01-31", "country": "FR"}
				""").getHeaders().getLocation();

		var response = restTemplate.getForEntity(location, String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat((String) JsonPath.read(response.getBody(), "$.userName")).isEqualTo("alice");
	}

	@Test
	void registerUser_shouldKeepBirthdateAndCountry_whenBothAreGiven() {
		var created = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
				""");

		var response = restTemplate.getForEntity(created.getHeaders().getLocation(), String.class);

		assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat((String) JsonPath.read(created.getBody(), "$.birthdate")).isEqualTo("2000-01-31");
		assertThat((String) JsonPath.read(created.getBody(), "$.country")).isEqualTo("FR");
		assertThat((String) JsonPath.read(response.getBody(), "$.birthdate")).isEqualTo("2000-01-31");
		assertThat((String) JsonPath.read(response.getBody(), "$.country")).isEqualTo("FR");
	}

	@Test
	void registerUser_shouldReturn422AndSaveNothing_whenUserIsMinor() {
		var response = register("""
				{"userName": "alice", "birthdate": "2020-01-31", "country": "FR"}
				""");

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat((String) JsonPath.read(response.getBody(), "$.detail")).isEqualTo("User must be an adult");
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void registerUser_shouldReturn422AndSaveNothing_whenUserDoesNotLiveInFrance() {
		var response = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "DE"}
				""");

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat((String) JsonPath.read(response.getBody(), "$.detail")).isEqualTo("User must live in France");
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void registerUser_shouldSaveTheCountryInUpperCase_whenItIsGivenInLowerCase() {
		var created = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "fr"}
				""");

		var response = restTemplate.getForEntity(created.getHeaders().getLocation(), String.class);

		assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat((String) JsonPath.read(response.getBody(), "$.country")).isEqualTo("FR");
	}

	@Test
	void registerUser_shouldKeepPhoneNumberAndGender_whenBothAreGiven() {
		var created = register("""
				{"userName": "alice", "birthdate": "2000-01-31", "country": "FR", "phoneNumber": "+33612345678", "gender": "FEMALE"}
				""");

		var response = restTemplate.getForEntity(created.getHeaders().getLocation(), String.class);

		assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat((String) JsonPath.read(created.getBody(), "$.phoneNumber")).isEqualTo("+33612345678");
		assertThat((String) JsonPath.read(created.getBody(), "$.gender")).isEqualTo("FEMALE");
		assertThat((String) JsonPath.read(response.getBody(), "$.phoneNumber")).isEqualTo("+33612345678");
		assertThat((String) JsonPath.read(response.getBody(), "$.gender")).isEqualTo("FEMALE");
	}

	private ResponseEntity<String> register(String json) {
		var headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		return restTemplate.postForEntity("/api/users", new HttpEntity<>(json, headers), String.class);
	}
}
