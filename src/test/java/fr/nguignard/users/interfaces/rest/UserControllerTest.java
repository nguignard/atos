package fr.nguignard.users.interfaces.rest;

import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.application.RegisterUserCommand;
import fr.nguignard.users.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(UserRestMapperImpl.class)
class UserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RegisterUser registerUser;

	@Test
	void registerUserReturnsCreatedWithLocationAndBody() throws Exception {
		var alice = new User("alice");
		ReflectionTestUtils.setField(alice, "id", 1L);
		given(registerUser.register(new RegisterUserCommand("alice"))).willReturn(alice);

		mockMvc.perform(post("/api/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"userName": "alice"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "/api/users/1"))
				.andExpect(content().json("""
						{"id": 1, "userName": "alice"}
						""", true));
	}
}
