package fr.nguignard.users.interfaces.rest;

import fr.nguignard.users.application.FindUser;
import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.application.UserNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@WebMvcTest(UserController.class)
@ImportAutoConfiguration(AopAutoConfiguration.class)
@Import({UserRestMapperImpl.class, CallLoggingAspect.class})
@ExtendWith(OutputCaptureExtension.class)
class CallLoggingAspectWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RegisterUser registerUser;

	@MockitoBean
	private FindUser findUser;

	@Test
	void getUser_shouldLogTheCall_whenTheControllerIsReached(CapturedOutput output) throws Exception {
		given(findUser.find(9L)).willThrow(new UserNotFoundException());

		mockMvc.perform(get("/api/users/9"));

		assertThat(output.getOut()).contains("GET /api/users/{id} threw UserNotFoundException");
	}

	@Test
	void registerUser_shouldLogOneLineWithStatus400_whenTheBodyIsMalformed(CapturedOutput output) throws Exception {
		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("{"));

		assertThat(output.getOut()).contains("POST /api/users -> 400");
	}

	@Test
	void registerUser_shouldLogOneLineWithStatus400_whenAFieldIsInvalid(CapturedOutput output) throws Exception {
		mockMvc.perform(post("/api/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"userName": "   ", "birthdate": "2000-01-31", "country": "FR"}
						"""));

		assertThat(output.getOut()).contains("POST /api/users -> 400");
	}
}
