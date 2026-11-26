package fr.nguignard.users;

import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class DemoUsersDefaultProfileTest {

	@Autowired
	private UserRepository userRepository;

	@Test
	void findAll_shouldReturnNothing_whenNoProfileIsActive() {
		var users = userRepository.findAll();

		assertThat(users).isEmpty();
	}
}
