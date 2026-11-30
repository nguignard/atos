package fr.nguignard.users;

import java.time.LocalDate;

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

		assertThat(users)
				.extracting(User::getUserName, User::getBirthdate, User::getCountry, User::getPhoneNumber, User::getGender)
				.containsExactlyInAnyOrder(
						tuple("alice", LocalDate.of(1990, 5, 12), "FR", null, null),
						tuple("bob", LocalDate.of(1985, 9, 23), "FR", BOB_PHONE_NUMBER, Gender.MALE));
	}
}
