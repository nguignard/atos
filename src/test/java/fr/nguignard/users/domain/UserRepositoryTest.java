package fr.nguignard.users.domain;

import java.time.LocalDate;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class UserRepositoryTest {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void findById_shouldReturnTheUser_whenUserIsSaved() {
		var saved = userRepository.save(new User("alice", LocalDate.of(2000, 1, 31), "FR"));
		entityManager.flush();
		entityManager.clear();

		var found = userRepository.findById(saved.getId());

		assertThat(found).hasValueSatisfying(user -> {
			assertThat(user.getId()).isEqualTo(saved.getId());
			assertThat(user.getUserName()).isEqualTo("alice");
		});
	}

	@Test
	void existsByUserNameIgnoreCase_shouldIgnoreTheCase_whenNameIsSaved() {
		userRepository.save(new User("alice", LocalDate.of(2000, 1, 31), "FR"));
		entityManager.flush();

		assertThat(userRepository.existsByUserNameIgnoreCase("ALICE")).isTrue();
		assertThat(userRepository.existsByUserNameIgnoreCase("bob")).isFalse();
	}

	@Test
	void save_shouldThrow_whenNameIsTakenWithAnotherCase() {
		userRepository.save(new User("alice", LocalDate.of(2000, 1, 31), "FR"));
		entityManager.flush();

		assertThatThrownBy(() -> {
			userRepository.save(new User("Alice", LocalDate.of(2000, 1, 31), "FR"));
			entityManager.flush();
		}).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void save_shouldThrow_whenNameIsBlank() {
		var user = new User("   ", LocalDate.of(2000, 1, 31), "FR");

		assertThatThrownBy(() -> {
			userRepository.save(user);
			entityManager.flush();
		}).isInstanceOf(ConstraintViolationException.class);
	}
}
