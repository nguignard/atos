package fr.nguignard.users.interfaces.rest;

import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(UserRestMapperImpl.class)
class GlobalExceptionHandlerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RegisterUser registerUser;

	@Test
	void registerUser_shouldReturn500WithoutInternalMessage_whenAnUnexpectedErrorOccurs() throws Exception {
		given(registerUser.register(any())).willThrow(new IllegalStateException("boom"));

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice"}
								"""))
				.andExpect(problem(500, "Internal Server Error"))
				.andExpect(content().string(not(containsString("boom"))))
				.andExpect(content().string(not(containsString("IllegalStateException"))));
	}

	@Test
	void registerUser_shouldReturn500_whenTheResponseBreaksTheContract() throws Exception {
		var nameless = new User(null);
		ReflectionTestUtils.setField(nameless, "id", 1L);
		given(registerUser.register(any())).willReturn(nameless);

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice"}
								"""))
				.andExpect(problem(500, "Internal Server Error"))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
	}

	@Test
	void registerUser_shouldReturn400_whenJsonIsMalformed() throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{"))
				.andExpect(problem(400, "Bad Request"));
	}

	@Test
	void registerUser_shouldReturn415_whenContentTypeIsNotJson() throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.TEXT_PLAIN)
						.content("alice"))
				.andExpect(problem(415, "Unsupported Media Type"));
	}

	@Test
	void users_shouldReturn405_whenMethodIsNotAllowed() throws Exception {
		mockMvc.perform(delete("/api/users"))
				.andExpect(problem(405, "Method Not Allowed"));
	}

	private static ResultMatcher problem(int httpStatus, String title) {
		return ResultMatcher.matchAll(
				status().is(httpStatus),
				content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
				jsonPath("$.type").value("about:blank"),
				jsonPath("$.status").value(httpStatus),
				jsonPath("$.title").value(title),
				jsonPath("$.instance").value("/api/users"));
	}
}
