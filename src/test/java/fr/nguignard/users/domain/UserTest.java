package fr.nguignard.users.domain;

import java.time.LocalDate;
import java.util.stream.Stream;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

	private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

	@Test
	void validate_shouldReportNothing_whenNameHasMaxLength() {
		var user = new User("a".repeat(User.MAX_USER_NAME_LENGTH), LocalDate.of(2000, 1, 31), "FR");

		var violations = validator.validate(user);

		assertThat(violations).isEmpty();
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {"   "})
	void validate_shouldReportUserName_whenNameIsMissingOrBlank(String userName) {
		var violations = validator.validate(new User(userName, LocalDate.of(2000, 1, 31), "FR"));

		assertThat(violations)
				.extracting(violation -> violation.getPropertyPath().toString())
				.containsExactly("userName");
	}

	@ParameterizedTest
	@MethodSource("invalidBirthdatesAndCountries")
	void validate_shouldReportTheField_whenBirthdateOrCountryIsInvalid(LocalDate birthdate, String country, String field) {
		var violations = validator.validate(new User("alice", birthdate, country));

		assertThat(violations)
				.extracting(violation -> violation.getPropertyPath().toString())
				.containsExactly(field);
	}

	private static Stream<Arguments> invalidBirthdatesAndCountries() {
		return Stream.of(
				Arguments.of(null, "FR", "birthdate"),
				Arguments.of(LocalDate.of(2999, 1, 1), "FR", "birthdate"),
				Arguments.of(LocalDate.of(2000, 1, 31), null, "country"));
	}

	@Test
	void validate_shouldReportUserName_whenNameIsTooLong() {
		var user = new User("a".repeat(User.MAX_USER_NAME_LENGTH + 1), LocalDate.of(2000, 1, 31), "FR");

		var violations = validator.validate(user);

		assertThat(violations)
				.extracting(violation -> violation.getPropertyPath().toString())
				.containsExactly("userName");
	}
}
