package fr.nguignard.users.application;

import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.springframework.stereotype.Service;

@Service
class FindUserService implements FindUser {

	private final UserRepository userRepository;

	FindUserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public User find(long id) {
		throw new UnsupportedOperationException("not implemented yet");
	}
}
