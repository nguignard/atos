package fr.nguignard.users;

import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("dev")
class DemoUsersDevProfileTest {

	@Autowired
	private UserRepository userRepository;

	@Test
	void findAll_shouldReturnTheDemoUsers_whenProfileIsDev() {
		var users = userRepository.findAll();

		assertThat(users).extracting(User::getUserName).containsExactlyInAnyOrder("alice", "bob");
	}
}
