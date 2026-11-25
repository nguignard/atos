package fr.nguignard.users.domain;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class UserRepositoryTest {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void savedUserCanBeReadBackById() {
		var saved = userRepository.save(new User("alice"));
		entityManager.flush();
		entityManager.clear();

		var found = userRepository.findById(saved.getId());

		assertThat(found).hasValueSatisfying(user -> {
			assertThat(user.getId()).isEqualTo(saved.getId());
			assertThat(user.getUserName()).isEqualTo("alice");
		});
	}

	@Test
	void existsByUserNameIgnoresTheCase() {
		userRepository.save(new User("alice"));
		entityManager.flush();

		assertThat(userRepository.existsByUserNameIgnoreCase("ALICE")).isTrue();
		assertThat(userRepository.existsByUserNameIgnoreCase("bob")).isFalse();
	}
}
