package fr.nguignard.users.application;

import fr.nguignard.users.domain.User;

public interface RegisterUser {

	User register(RegisterUserCommand command);
}
