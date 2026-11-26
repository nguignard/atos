package fr.nguignard.users.interfaces.rest;

import java.time.LocalDate;
import java.util.stream.Stream;

import fr.nguignard.users.application.FindUser;
import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.application.RegisterUserCommand;
import fr.nguignard.users.application.UserNameAlreadyTakenException;
import fr.nguignard.users.application.UserNotFoundException;
import fr.nguignard.users.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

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
				.andExpect(content().json("""
						{"id": 1, "userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
						""", JsonCompareMode.STRICT));
	}

	@Test
	void registerUser_shouldReturn201_whenUserNameHasMaxLength() throws Exception {
		var maxLengthName = "a".repeat(User.MAX_USER_NAME_LENGTH);
		given(registerUser.register(new RegisterUserCommand(maxLengthName, null, null))).willReturn(user(1L, maxLengthName));

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"userName\": \"" + maxLengthName + "\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.userName").value(maxLengthName));
	}

	@ParameterizedTest
	@MethodSource("invalidBodies")
	void registerUser_shouldReturn400WithTheFieldAndAClearMessage_whenUserNameIsInvalid(String body, String message) throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors[0].field").value("userName"))
				.andExpect(jsonPath("$.errors[0].message").value(message));

		then(registerUser).shouldHaveNoInteractions();
	}

	@Test
	void registerUser_shouldReturn409_whenUserNameIsAlreadyTaken() throws Exception {
		given(registerUser.register(any())).willThrow(new UserNameAlreadyTakenException());

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "Alice"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.title").value("Conflict"))
				.andExpect(jsonPath("$.detail").value("User name is already taken"))
				.andExpect(jsonPath("$.instance").value("/api/users"));
	}

	@Test
	void getUser_shouldReturn200WithTheUser_whenUserExists() throws Exception {
		given(findUser.find(1L)).willReturn(user(1L, "alice"));

		mockMvc.perform(get("/api/users/1"))
				.andExpect(status().isOk())
				.andExpect(content().json("""
						{"id": 1, "userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
						""", JsonCompareMode.STRICT));
	}

	@Test
	void getUser_shouldReturn404_whenUserDoesNotExist() throws Exception {
		given(findUser.find(99L)).willThrow(new UserNotFoundException());

		mockMvc.perform(get("/api/users/99"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Not Found"))
				.andExpect(jsonPath("$.detail").value("User not found"))
				.andExpect(jsonPath("$.instance").value("/api/users/99"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"0", "abc", "99999999999999999999"})
	void getUser_shouldReturn400_whenIdIsNotValid(String id) throws Exception {
		mockMvc.perform(get("/api/users/" + id))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));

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
		return Stream.of(
				Arguments.of("{}", "is required"),
				Arguments.of("""
						{"userName": ""}""", "must not be blank"),
				Arguments.of("""
						{"userName": "   "}""", "must not be blank"),
				Arguments.of("{\"userName\": \"" + "a".repeat(maxLength + 1) + "\"}", tooLong),
				Arguments.of("{\"userName\": \" " + "a".repeat(maxLength) + " \"}", tooLong));
	}
}
