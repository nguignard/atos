package fr.nguignard.users.interfaces.rest;

import fr.nguignard.users.application.FindUser;
import fr.nguignard.users.application.RegisterUser;
import fr.nguignard.users.interfaces.rest.api.UsersApi;
import fr.nguignard.users.interfaces.rest.model.UserCreationRequest;
import fr.nguignard.users.interfaces.rest.model.UserResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
class UserController implements UsersApi {

	private final RegisterUser registerUser;
	private final FindUser findUser;
	private final UserRestMapper mapper;

	UserController(RegisterUser registerUser, FindUser findUser, UserRestMapper mapper) {
		this.registerUser = registerUser;
		this.findUser = findUser;
		this.mapper = mapper;
	}

	@Override
	public ResponseEntity<UserResponse> registerUser(UserCreationRequest userCreationRequest) {
		var user = registerUser.register(mapper.toCommand(userCreationRequest));
		var location = UriComponentsBuilder.fromPath(PATH_GET_USER).buildAndExpand(user.getId()).toUri();
		return ResponseEntity.created(location).body(mapper.toResponse(user));
	}

	@Override
	public ResponseEntity<UserResponse> getUser(Long id) {
		return ResponseEntity.ok(mapper.toResponse(findUser.find(id)));
	}
}
