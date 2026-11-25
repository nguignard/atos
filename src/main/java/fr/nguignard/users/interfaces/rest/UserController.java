package fr.nguignard.users.interfaces.rest;

import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.interfaces.rest.api.UsersApi;
import fr.nguignard.users.interfaces.rest.model.UserCreationRequest;
import fr.nguignard.users.interfaces.rest.model.UserResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class UserController implements UsersApi {

	private final RegisterUser registerUser;
	private final UserRestMapper mapper;

	UserController(RegisterUser registerUser, UserRestMapper mapper) {
		this.registerUser = registerUser;
		this.mapper = mapper;
	}

	@Override
	public ResponseEntity<UserResponse> registerUser(UserCreationRequest userCreationRequest) {
		throw new UnsupportedOperationException("not implemented yet");
	}
}
