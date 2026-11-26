package fr.nguignard.users.application;

import java.time.LocalDate;

import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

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
	void register_shouldSaveTheUserAndReturnIt_whenUserNameIsFree() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR"));

		assertThat(result.getUserName()).isEqualTo("alice");
	}

	@Test
	void register_shouldTrimTheUserName_whenItHasSpacesAround() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("  alice  ", LocalDate.of(2000, 1, 31), "FR"));

		assertThat(result.getUserName()).isEqualTo("alice");
	}

	@Test
	void register_shouldThrowUserNameAlreadyTaken_whenUserNameExists() {
		given(userRepository.existsByUserNameIgnoreCase("Alice")).willReturn(true);

		assertThatThrownBy(() -> registerUserService.register(new RegisterUserCommand("Alice", LocalDate.of(2000, 1, 31), "FR")))
				.isInstanceOf(UserNameAlreadyTakenException.class);
		then(userRepository).should(never()).save(any());
	}

	@Test
	void register_shouldThrowUserNameAlreadyTaken_whenTheDatabaseRefusesADuplicate() {
		given(userRepository.save(any())).willThrow(new DataIntegrityViolationException("uk_users_user_name_key"));

		assertThatThrownBy(() -> registerUserService.register(new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR")))
				.isInstanceOf(UserNameAlreadyTakenException.class);
	}
}
