package fr.nguignard.users.application;

import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class RegisterUserServiceTest {

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private RegisterUserService registerUserService;

	@Test
	void registerSavesTheUserAndReturnsIt() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("alice"));

		assertThat(result.getUserName()).isEqualTo("alice");
	}

	@Test
	void registerTrimsTheUserName() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("  alice  "));

		assertThat(result.getUserName()).isEqualTo("alice");
	}

	@Test
	void registerRefusesATakenUserName() {
		given(userRepository.existsByUserNameIgnoreCase("Alice")).willReturn(true);

		assertThatThrownBy(() -> registerUserService.register(new RegisterUserCommand("Alice")))
				.isInstanceOf(UserNameAlreadyTakenException.class);
		then(userRepository).should(never()).save(any());
	}
}
