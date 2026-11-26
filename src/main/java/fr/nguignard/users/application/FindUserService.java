package fr.nguignard.users.application;

import fr.nguignard.users.domain.User;
import fr.nguignard.users.domain.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class FindUserService implements FindUser {

	private final UserRepository userRepository;

	FindUserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public User find(long id) {
		return userRepository.findById(id).orElseThrow(UserNotFoundException::new);
	}
}
