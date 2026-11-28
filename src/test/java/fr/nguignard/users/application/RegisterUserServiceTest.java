package fr.nguignard.users.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import fr.nguignard.users.domain.Gender;
import fr.nguignard.users.domain.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class RegisterUserServiceTest {

	private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

	private static final LocalDate TODAY = LocalDate.of(2026, 11, 26);

	@Mock
	private UserRepository userRepository;

	private RegisterUserService registerUserService;

	@BeforeEach
	void setUp() {
		registerUserService = serviceOn(TODAY);
	}

	private RegisterUserService serviceOn(LocalDate today) {
		var clock = Clock.fixed(today.atStartOfDay(PARIS).toInstant(), PARIS);
		return new RegisterUserService(userRepository, clock);
	}

	@Test
	void register_shouldSaveTheUserAndReturnIt_whenUserIsAnAdultFrenchResident() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR"));

		assertThat(result.getUserName()).isEqualTo("alice");
	}

	@Test
	void register_shouldTrimTheUserName_whenItHasSpacesAround() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("  alice  ", LocalDate.of(2000, 1, 31), "FR"));

		assertThat(result.getUserName()).isEqualTo("alice");
	}

	@Test
	void register_shouldSavePhoneNumberAndGender_whenBothAreGiven() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(
				new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR", "+33612345678", Gender.FEMALE));

		assertThat(result.getPhoneNumber()).isEqualTo("+33612345678");
		assertThat(result.getGender()).isEqualTo(Gender.FEMALE);
	}

	@Test
	void register_shouldSaveThePhoneNumberWithoutDots_whenItHasDots() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(
				new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR", "+33.6.12.34.56.78", null));

		assertThat(result.getPhoneNumber()).isEqualTo("+33612345678");
	}

	@ParameterizedTest
	@CsvSource({
			"2026-11-26, 2008-11-26",
			"2026-02-28, 2008-02-29"})
	void register_shouldSaveTheUser_whenUserTurns18Today(LocalDate today, LocalDate birthdate) {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = serviceOn(today).register(new RegisterUserCommand("alice", birthdate, "FR"));

		assertThat(result.getBirthdate()).isEqualTo(birthdate);
	}

	@ParameterizedTest
	@CsvSource({
			"2026-11-26, 2008-11-27",
			"2026-02-27, 2008-02-29"})
	void register_shouldThrowUserIsMinor_whenUserIsUnder18(LocalDate today, LocalDate birthdate) {
		var service = serviceOn(today);

		assertThatThrownBy(() -> service.register(new RegisterUserCommand("alice", birthdate, "FR")))
				.isInstanceOf(UserIsMinorException.class);
		then(userRepository).should(never()).save(any());
	}

	@ParameterizedTest
	@ValueSource(strings = {"GP", "MQ", "GF", "RE", "YT", "PM", "BL", "MF", "WF", "PF", "NC"})
	void register_shouldSaveTheUser_whenUserLivesInAFrenchOverseasTerritory(String country) {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), country));

		assertThat(result.getCountry()).isEqualTo(country);
	}

	@ParameterizedTest
	@ValueSource(strings = {"DE", "TF"})
	void register_shouldThrowUserDoesNotLiveInFrance_whenCountryIsNotFrance(String country) {
		var command = new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), country);

		assertThatThrownBy(() -> registerUserService.register(command))
				.isInstanceOf(UserDoesNotLiveInFranceException.class);
		then(userRepository).should(never()).save(any());
	}

	@Test
	void register_shouldSaveTheCountryInUpperCase_whenItIsGivenInLowerCase() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());

		var result = registerUserService.register(new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "fr"));

		assertThat(result.getCountry()).isEqualTo("FR");
	}

	@Test
	void register_shouldSaveTheUser_whenNameIsAlreadyUsed() {
		given(userRepository.save(any())).willAnswer(returnsFirstArg());
		registerUserService.register(new RegisterUserCommand("alice", LocalDate.of(2000, 1, 31), "FR"));

		var result = registerUserService.register(new RegisterUserCommand("Alice", LocalDate.of(2000, 1, 31), "FR"));

		assertThat(result.getUserName()).isEqualTo("Alice");
		then(userRepository).should(times(2)).save(any());
	}
}
