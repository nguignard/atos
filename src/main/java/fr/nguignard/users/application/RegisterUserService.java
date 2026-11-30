package fr.nguignard.users.application;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RegisterUserService implements RegisterUser {

	private static final int ADULT_AGE = 18;

	// Inhabited French territories; TF has no residents.
	private static final Set<String> FRENCH_TERRITORIES = Set.of("FR", "GP", "MQ", "GF", "RE", "YT", "PM", "BL", "MF", "WF", "PF", "NC");

	private final UserRepository userRepository;

	private final Clock clock;

	RegisterUserService(UserRepository userRepository, Clock clock) {
		this.userRepository = userRepository;
		this.clock = clock;
	}

	@Override
	public User register(RegisterUserCommand command) {
		if (isMinor(command.birthdate())) {
			throw new UserIsMinorException();
		}
		var country = command.country().toUpperCase(Locale.ROOT);
		if (!FRENCH_TERRITORIES.contains(country)) {
			throw new UserDoesNotLiveInFranceException();
		}
		// strip, not trim: it also removes the Unicode spaces.
		var userName = command.userName().strip();
		return userRepository.save(new User(userName, command.birthdate(), country, withoutDots(command.phoneNumber()), command.gender()));
	}

	private boolean isMinor(LocalDate birthdate) {
		return birthdate.plusYears(ADULT_AGE).isAfter(LocalDate.now(clock));
	}

	private static String withoutDots(String phoneNumber) {
		return phoneNumber == null ? null : phoneNumber.replace(".", "");
	}
}
