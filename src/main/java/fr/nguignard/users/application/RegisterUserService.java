package fr.nguignard.users.application;

import java.time.Clock;
import java.time.LocalDate;

import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RegisterUserService implements RegisterUser {

	static final int ADULT_AGE = 18;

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
		var userName = command.userName().strip();
		if (userRepository.existsByUserNameIgnoreCase(userName)) {
			throw new UserNameAlreadyTakenException();
		}
		try {
			return userRepository.save(new User(userName, command.birthdate(), command.country()));
		} catch (DataIntegrityViolationException exception) {
			throw new UserNameAlreadyTakenException();
		}
	}

	private boolean isMinor(LocalDate birthdate) {
		return birthdate.plusYears(ADULT_AGE).isAfter(LocalDate.now(clock));
	}
}
