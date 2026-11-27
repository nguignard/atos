package fr.nguignard.users.domain;

import java.time.LocalDate;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class UserRepositoryTest {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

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
	void findById_shouldReturnPhoneNumberAndGender_whenBothAreSaved() {
		var saved = userRepository.save(new User("alice", LocalDate.of(2000, 1, 31), "FR", "+33612345678", Gender.FEMALE));
		entityManager.flush();
		entityManager.clear();

		var found = userRepository.findById(saved.getId());

		assertThat(found).hasValueSatisfying(user -> {
			assertThat(user.getPhoneNumber()).isEqualTo("+33612345678");
			assertThat(user.getGender()).isEqualTo(Gender.FEMALE);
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
	void save_shouldKeepBothUsers_whenNameIsTakenWithAnotherCase() {
		userRepository.save(new User("alice", LocalDate.of(2000, 1, 31), "FR"));

		userRepository.save(new User("Alice", LocalDate.of(2000, 1, 31), "FR"));
		entityManager.flush();

		assertThat(userRepository.findAll())
				.extracting(User::getUserName)
				.containsExactlyInAnyOrder("alice", "Alice");
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"INSERT INTO users (user_name, user_name_key, country) VALUES ('alice', 'alice', 'FR')",
			"INSERT INTO users (user_name, user_name_key, birthdate) VALUES ('alice', 'alice', DATE '2000-01-31')"})
	void insert_shouldBeRefusedByTheDatabase_whenBirthdateOrCountryIsMissing(String insert) {
		assertThatThrownBy(() -> jdbcTemplate.update(insert))
				.isInstanceOf(DataIntegrityViolationException.class);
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
