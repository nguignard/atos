package fr.nguignard.users.interfaces.rest;

import fr.nguignard.users.application.RegisterUserCommand;
import fr.nguignard.users.domain.User;
import fr.nguignard.users.interfaces.rest.model.UserCreationRequest;
import fr.nguignard.users.interfaces.rest.model.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR, unmappedSourcePolicy = ReportingPolicy.ERROR)
interface UserRestMapper {

	RegisterUserCommand toCommand(UserCreationRequest request);

	UserResponse toResponse(User user);
}
