package fr.nguignard.users.interfaces.rest;

import java.time.LocalDate;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.nguignard.users.application.FindUser;
import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.application.RegisterUserCommand;
import fr.nguignard.users.application.UserDoesNotLiveInFranceException;
import fr.nguignard.users.application.UserIsMinorException;
import fr.nguignard.users.application.UserNotFoundException;
import fr.nguignard.users.domain.Gender;
import fr.nguignard.users.domain.User;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(UserRestMapperImpl.class)
class UserControllerTest {

	private static final String BIRTHDATE = "2000-01-31";
	private static final String COUNTRY = "FR";
	private static final int USER_NAME_MAX = 200;
	private static final String TRAP = "<script>trap</script>";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RegisterUser registerUser;

	@MockitoBean
	private FindUser findUser;

	@Test
	void registerUser_shouldReturn201WithLocationAndBody_whenUserNameIsValid() throws Exception {
		given(registerUser.register(new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR"))).willReturn(user(1L, "alice"));

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "/api/users/1"))
				.andExpectAll(alice(null, null));
	}

	@Test
	void registerUser_shouldReturn201_whenUserNameHasMaxLength() throws Exception {
		var maxLengthName = "a".repeat(User.MAX_USER_NAME_LENGTH);
		given(registerUser.register(new RegisterUserCommand(maxLengthName, LocalDate.of(2000, 1, 31), "FR")))
				.willReturn(user(1L, maxLengthName));

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body(maxLengthName, BIRTHDATE, COUNTRY)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.userName").value(maxLengthName));
	}

	@Test
	void registerUser_shouldReturn201_whenUserNameHas200Characters() throws Exception {
		var longestName = "a".repeat(USER_NAME_MAX);
		given(registerUser.register(any())).willReturn(user(1L, longestName));

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body(longestName, BIRTHDATE, COUNTRY)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.userName").value(longestName));
	}

	@Test
	void registerUser_shouldReturn400_whenUserNameHas201Characters() throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body("a".repeat(USER_NAME_MAX + 1), BIRTHDATE, COUNTRY)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("userName"))
				.andExpect(jsonPath("$.errors[0].message").value("must be at most " + USER_NAME_MAX + " characters"));
	}

	@Test
	void registerUser_shouldReturnPhoneNumberAndGender_whenBothAreGiven() throws Exception {
		var command = new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR", "+33612345678", Gender.FEMALE);
		var user = new User("alice", LocalDate.of(2000, 1, 31), "FR", "+33612345678", Gender.FEMALE);
		ReflectionTestUtils.setField(user, "id", 1L);
		given(registerUser.register(command)).willReturn(user);

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice", "birthdate": "2000-01-31", "country": "FR", "phoneNumber": "+33612345678", "gender": "FEMALE"}
								"""))
				.andExpect(status().isCreated())
				.andExpectAll(alice("+33612345678", "FEMALE"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"+33612345678", "+33.6.12.34.56.78"})
	void registerUser_shouldReturn201_whenPhoneNumberIsInE164WithOrWithoutDots(String phoneNumber) throws Exception {
		given(registerUser.register(any())).willReturn(user(1L, "alice"));

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body(phoneNumber)))
				.andExpect(status().isCreated());
	}

	@ParameterizedTest
	@MethodSource("invalidBodies")
	void registerUser_shouldReturn400WithTheFieldAndAClearMessage_whenInputIsInvalid(String body, String field, String message) throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors[0].field").value(field))
				.andExpect(jsonPath("$.errors[0].message").value(message));

		then(registerUser).shouldHaveNoInteractions();
	}

	@Test
	void registerUser_shouldNotEchoTheValue_whenAFieldIsInvalid() throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body("alice", BIRTHDATE, TRAP)))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(content().string(not(containsString(TRAP))));
	}

	@Test
	void registerUser_shouldReturn422_whenUserIsMinor() throws Exception {
		given(registerUser.register(any())).willThrow(new UserIsMinorException());

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice", "birthdate": "2010-01-31", "country": "FR"}
								"""))
				.andExpect(status().isUnprocessableContent())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(422))
				.andExpect(jsonPath("$.title").value("Unprocessable Content"))
				.andExpect(jsonPath("$.detail").value("User must be an adult"));
	}

	@Test
	void registerUser_shouldReturn422_whenUserDoesNotLiveInFrance() throws Exception {
		given(registerUser.register(any())).willThrow(new UserDoesNotLiveInFranceException());

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice", "birthdate": "2000-01-31", "country": "DE"}
								"""))
				.andExpect(status().isUnprocessableContent())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(422))
				.andExpect(jsonPath("$.title").value("Unprocessable Content"))
				.andExpect(jsonPath("$.detail").value("User must live in France"));
	}

	@Test
	void getUser_shouldReturn200WithTheUser_whenUserExists() throws Exception {
		given(findUser.find(1L)).willReturn(user(1L, "alice"));

		mockMvc.perform(get("/api/users/1"))
				.andExpect(status().isOk())
				.andExpectAll(alice(null, null));
	}

	@Test
	void getUser_shouldReturn404_whenUserDoesNotExist() throws Exception {
		given(findUser.find(99L)).willThrow(new UserNotFoundException());

		mockMvc.perform(get("/api/users/99"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Not Found"))
				.andExpect(jsonPath("$.detail").value("User not found"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"0", "abc", "99999999999999999999"})
	void getUser_shouldReturn400_whenIdIsNotValid(String id) throws Exception {
		mockMvc.perform(get("/api/users/" + id))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Invalid request content."))
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors[0].field").value("id"))
				.andExpect(jsonPath("$.errors[0].message").value("must be a positive integer"));

		then(findUser).shouldHaveNoInteractions();
	}

	private static User user(long id, String userName) {
		var user = new User(userName, LocalDate.of(2000, 1, 31), "FR");
		ReflectionTestUtils.setField(user, "id", id);
		return user;
	}

	private static Stream<Arguments> invalidBodies() {
		var maxLength = User.MAX_USER_NAME_LENGTH;
		var tooLong = "must be at most " + maxLength + " characters";
		var notACountry = "must be an ISO 3166-1 alpha-2 country code";
		var notE164 = "must be in the E.164 format: + then the country code and the number, up to 15 digits,"
				+ " like +33612345678 or +33.6.12.34.56.78";
		var notAGender = "must be one of MALE, FEMALE, OTHER";
		return Stream.of(
				Arguments.of(body(null, BIRTHDATE, COUNTRY), "userName", "is required"),
				Arguments.of(body("", BIRTHDATE, COUNTRY), "userName", "must not be blank"),
				Arguments.of(body("   ", BIRTHDATE, COUNTRY), "userName", "must not be blank"),
				Arguments.of(body("a".repeat(maxLength + 1), BIRTHDATE, COUNTRY), "userName", tooLong),
				Arguments.of(body(" " + "a".repeat(maxLength) + " ", BIRTHDATE, COUNTRY), "userName", tooLong),
				Arguments.of(body("alice", null, COUNTRY), "birthdate", "is required"),
				Arguments.of(body("alice", "31/01/2000", COUNTRY), "birthdate", "must be a date in the format yyyy-MM-dd"),
				Arguments.of(body("alice", "2999-01-01", COUNTRY), "birthdate", "must be in the past"),
				Arguments.of(body("alice", BIRTHDATE, null), "country", "is required"),
				Arguments.of(body("alice", BIRTHDATE, "FRA"), "country", notACountry),
				Arguments.of(body("alice", BIRTHDATE, "XX"), "country", notACountry),
				Arguments.of(body(""), "phoneNumber", notE164),
				Arguments.of(body("+0612345678"), "phoneNumber", notE164),
				Arguments.of(body("+3361234567890123"), "phoneNumber", notE164),
				Arguments.of(body("+33..612345678"), "phoneNumber", notE164),
				Arguments.of(bodyWithGender("male"), "gender", notAGender),
				Arguments.of(bodyWithGender("UNKNOWN"), "gender", notAGender),
				Arguments.of(bodyWithGender(""), "gender", notAGender));
	}

	private static String bodyWithGender(String gender) {
		return "{\"userName\": \"alice\", \"birthdate\": \"%s\", \"country\": \"%s\", \"gender\": \"%s\"}"
				.formatted(BIRTHDATE, COUNTRY, gender);
	}

	private static String body(String phoneNumber) {
		return body("alice", BIRTHDATE, COUNTRY, phoneNumber);
	}

	private static String body(String userName, String birthdate, String country) {
		return body(userName, birthdate, country, null);
	}

	private static String body(String userName, String birthdate, String country, String phoneNumber) {
		return Stream.of(field("userName", userName), field("birthdate", birthdate), field("country", country),
						field("phoneNumber", phoneNumber))
				.filter(Objects::nonNull)
				.collect(Collectors.joining(", ", "{", "}"));
	}

	private static String field(String name, String value) {
		return value == null ? null : "\"%s\": \"%s\"".formatted(name, value);
	}

	private static ResultMatcher[] alice(@Nullable String phoneNumber, @Nullable String gender) {
		return new ResultMatcher[] {
				jsonPath("$.length()").value(6),
				jsonPath("$.id").value(1),
				jsonPath("$.userName").value("alice"),
				jsonPath("$.birthdate").value("2000-01-31"),
				jsonPath("$.country").value("FR"),
				jsonPath("$.phoneNumber").value(phoneNumber),
				jsonPath("$.gender").value(gender)};
	}
}
