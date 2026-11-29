package fr.nguignard.users.interfaces.rest;

import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import fr.nguignard.users.application.FindUser;
import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.application.UserIsMinorException;
import fr.nguignard.users.application.UserNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@WebMvcTest(UserController.class)
@ImportAutoConfiguration(AopAutoConfiguration.class)
@Import({UserRestMapperImpl.class, CallLoggingAspect.class})
@ExtendWith(OutputCaptureExtension.class)
class CallLoggingAspectWebTest {

	private static final Duration SLOW_CALL = Duration.ofMillis(50);

	private static final String GET_ROUTE = "GET /api/users/{id} ";

	private static final String POST_ROUTE = "POST /api/users ";

	private static final Pattern REFUSED_GET_LINE = Pattern.compile("GET /api/users/\\{id} -> 404 in (\\d+) ms");

	private static final String VALID_BODY = """
			{"userName": "alice", "birthdate": "2000-01-31", "country": "FR"}
			""";

	private static final int UNPROCESSABLE = 422;

	private static final int SERVER_ERROR = 500;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RegisterUser registerUser;

	@MockitoBean
	private FindUser findUser;

	@Test
	void getUser_shouldLogTheCauseThenTheStatusWithTheTimeFromTheControllerCall_whenTheUserIsUnknown(CapturedOutput output)
			throws Exception {
		given(findUser.find(9L)).willAnswer(invocation -> {
			Thread.sleep(SLOW_CALL.toMillis());
			throw new UserNotFoundException();
		});

		mockMvc.perform(get("/api/users/9"));

		assertThat(linesOf(output, GET_ROUTE)).satisfiesExactly(
				cause -> assertThat(cause).contains(GET_ROUTE + "threw UserNotFoundException", "id=9"),
				status -> {
					var duration = REFUSED_GET_LINE.matcher(status);
					assertThat(duration.find()).isTrue();
					assertThat(Long.parseLong(duration.group(1))).isGreaterThanOrEqualTo(SLOW_CALL.toMillis());
				});
	}

	@Test
	void registerUser_shouldLogOneLineWithStatus400_whenTheControllerIsNeverReached(CapturedOutput output)
			throws Exception {
		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("{"));

		assertThat(linesOf(output, POST_ROUTE)).satisfiesExactly(
				status -> assertThat(status).contains(POST_ROUTE + "-> 400 in"));
	}

	@ParameterizedTest
	@MethodSource("refusals")
	void registerUser_shouldLogTheCauseThenTheStatus_whenTheRuleOrTheServerRefusesTheCall(RuntimeException refusal,
			int httpStatus, CapturedOutput output) throws Exception {
		willThrow(refusal).given(registerUser).register(any());

		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY));

		assertThat(linesOf(output, POST_ROUTE)).satisfiesExactly(
				cause -> assertThat(cause).contains(POST_ROUTE + "threw " + refusal.getClass().getSimpleName()),
				status -> assertThat(status).contains(POST_ROUTE + "-> " + httpStatus + " in"));
	}

	private static Stream<Arguments> refusals() {
		return Stream.of(
				Arguments.of(new UserIsMinorException(), UNPROCESSABLE),
				Arguments.of(new IllegalStateException(), SERVER_ERROR));
	}

	private static List<String> linesOf(CapturedOutput output, String route) {
		return output.getOut().lines().filter(line -> line.contains(route)).toList();
	}
}
