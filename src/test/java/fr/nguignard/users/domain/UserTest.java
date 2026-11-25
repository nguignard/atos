package fr.nguignard.users.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

	@Test
	void constructor_shouldKeepTheName_whenNameHasMaxLength() {
		// Given
		var userName = "a".repeat(User.MAX_USER_NAME_LENGTH);

		// When
		var user = new User(userName);

		// Then
		assertThat(user.getUserName()).isEqualTo(userName);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {"   "})
	void constructor_shouldThrow_whenNameIsMissingOrBlank(String userName) {
		// When / Then
		assertThatThrownBy(() -> new User(userName))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void constructor_shouldThrow_whenNameIsTooLong() {
		// Given
		var userName = "a".repeat(User.MAX_USER_NAME_LENGTH + 1);

		// When / Then
		assertThatThrownBy(() -> new User(userName))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
