package fr.nguignard.users.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import fr.nguignard.users.application.FindUser;
import fr.nguignard.users.application.RegisterUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import static org.assertj.core.api.Assertions.assertThat;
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
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

	private static final String TRAP = "trap-value-alice";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RegisterUser registerUser;

	@MockitoBean
	private FindUser findUser;

	@Test
	void registerUser_shouldReturn500WithoutInternalMessage_whenAnUnexpectedErrorOccurs() throws Exception {
		given(registerUser.register(any())).willThrow(new IllegalStateException("boom"));

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
								"""))
				.andExpectAll(problem(500, "Internal Server Error"))
				.andExpect(content().string(not(containsString("boom"))))
				.andExpect(content().string(not(containsString("IllegalStateException"))));
	}

	@Test
	void registerUser_shouldLogAnErrorIdAndNeverTheMessage_whenAnUnexpectedErrorOccurs(CapturedOutput output) throws Exception {
		given(registerUser.register(any())).willThrow(new IllegalStateException(TRAP, new IllegalArgumentException(TRAP)));

		var response = mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
								"""))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.errorId").isNotEmpty())
				.andReturn().getResponse().getContentAsString();

		String errorId = JsonPath.read(response, "$.errorId");
		assertThat(output.getOut()).contains(errorId).doesNotContain(TRAP);
	}

	@ParameterizedTest
	@ValueSource(strings = {"{", ""})
	void registerUser_shouldReturn400_whenBodyIsMalformedOrEmpty(String body) throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpectAll(problem(400, "Bad Request"));
	}

	@Test
	void registerUser_shouldReturn415_whenContentTypeIsNotJson() throws Exception {
		mockMvc.perform(post("/api/users")
						.contentType(MediaType.TEXT_PLAIN)
						.content("alice"))
				.andExpectAll(problem(415, "Unsupported Media Type"));
	}

	@Test
	void users_shouldReturn405_whenMethodIsNotAllowed() throws Exception {
		mockMvc.perform(delete("/api/users"))
				.andExpectAll(problem(405, "Method Not Allowed"));
	}

	private static ResultMatcher[] problem(int httpStatus, String title) {
		return new ResultMatcher[] {
				status().is(httpStatus),
				content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
				jsonPath("$.type").doesNotExist(),
				jsonPath("$.status").value(httpStatus),
				jsonPath("$.title").value(title)};
	}
}
