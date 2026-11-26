package fr.nguignard.users.interfaces.rest;

import fr.nguignard.users.application.UserNameAlreadyTakenException;
import fr.nguignard.users.application.UserNotFoundException;
import fr.nguignard.users.interfaces.rest.model.FieldError;
import jakarta.validation.ConstraintViolation;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
			MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var errors = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldError(error.getField(), messageOf(error)))
				.toList();
		exception.getBody().setProperty("errors", errors);
		return super.handleMethodArgumentNotValid(exception, headers, status, request);
	}

	private static String messageOf(org.springframework.validation.FieldError error) {
		return switch (error.getCode()) {
			case "NotNull" -> "is required";
			// The only pattern in the contract is the not-blank rule. A new pattern needs its own message.
			case "Pattern" -> "must not be blank";
			case "Size" -> "must be at most " + maxOf(error) + " characters";
			case null, default -> error.getDefaultMessage();
		};
	}

	private static Object maxOf(org.springframework.validation.FieldError error) {
		return error.unwrap(ConstraintViolation.class).getConstraintDescriptor().getAttributes().get("max");
	}

	@ExceptionHandler(UserNameAlreadyTakenException.class)
	ProblemDetail handleUserNameAlreadyTaken() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "User name is already taken");
	}

	@ExceptionHandler(UserNotFoundException.class)
	ProblemDetail handleUserNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "User not found");
	}

	@ExceptionHandler(Exception.class)
	ProblemDetail handleUnexpected(Exception exception) {
		logger.error("Unexpected error", exception);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
	}
}
