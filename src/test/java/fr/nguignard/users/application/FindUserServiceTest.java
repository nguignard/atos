package fr.nguignard.users.application;

import java.util.Optional;

import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class FindUserServiceTest {

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private FindUserService findUserService;



	@Test
	void find_shouldReturnTheUser_whenUserExists() {
		var alice = new User("alice");


		given(userRepository.findById(1L)).willReturn(Optional.of(alice));

		var result = findUserService.find(1L);


		assertThat(result).isSameAs(alice);
	}
}
