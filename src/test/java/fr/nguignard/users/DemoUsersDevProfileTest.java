package fr.nguignard.users;

import fr.nguignard.users.domain.Gender;
import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

// @DataJpaTest gives this test its own H2 database: the demo users cannot leak into the other tests.
@DataJpaTest
@ActiveProfiles("dev")
class DemoUsersDevProfileTest {

	private static final String BOB_PHONE_NUMBER = "+33612345678";

	@Autowired
	private UserRepository userRepository;

	@Test
	void findAll_shouldReturnTheDemoUsers_whenProfileIsDev() {
		var users = userRepository.findAll();

		assertThat(users).extracting(User::getUserName, User::getPhoneNumber, User::getGender).containsExactlyInAnyOrder(
				tuple("alice", null, null),
				tuple("bob", BOB_PHONE_NUMBER, Gender.MALE));
	}

	@Test
	void findAll_shouldGiveTheDemoUsersABirthdateAndFrance_whenProfileIsDev() {
		var users = userRepository.findAll();

		assertThat(users).extracting(User::getBirthdate).doesNotContainNull();
		assertThat(users).extracting(User::getCountry).containsOnly("FR");
	}
}
