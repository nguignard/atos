package fr.nguignard.users.interfaces.rest;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;

import fr.nguignard.users.application.UserDoesNotLiveInFranceException;
import fr.nguignard.users.application.UserIsMinorException;
import fr.nguignard.users.application.UserNameAlreadyTakenException;
import fr.nguignard.users.application.UserNotFoundException;
import fr.nguignard.users.interfaces.rest.model.FieldError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final String PHONE_NUMBER = "phoneNumber";

	static final String NOT_E164 = "must be in the E.164 format: + then the country code and the number, up to 15 digits,"
			+ " like +33612345678 or +33.6.12.34.56.78";

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
			@NonNull MethodArgumentNotValidException exception, @NonNull HttpHeaders headers,
			@NonNull HttpStatusCode status, @NonNull WebRequest request) {
		var errors = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldError(error.getField(), messageOf(error)))
				.toList();
		exception.getBody().setProperty("errors", errors);
		return super.handleMethodArgumentNotValid(exception, headers, status, request);
	}

	private static String messageOf(org.springframework.validation.FieldError error) {
		return switch (error.getCode()) {
			case "NotNull" -> "is required";
			case "Pattern" -> PHONE_NUMBER.equals(error.getField()) ? NOT_E164 : "must not be blank";
			case "Size" -> "must be at most " + maxOf(error) + " characters";
			case "Past" -> "must be in the past";
			case null, default -> error.getDefaultMessage();
		};
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(
			@NonNull HttpMessageNotReadableException exception, @NonNull HttpHeaders headers,
			@NonNull HttpStatusCode status, @NonNull WebRequest request) {
		if (exception.getCause() instanceof InvalidFormatException invalid && invalid.getTargetType() == LocalDate.class) {
			return badField(exception, fieldOf(invalid), "must be a date in the format yyyy-MM-dd", headers, status, request);
		}
		if (exception.getCause() instanceof ValueInstantiationException invalid && invalid.getType().isEnumType()) {
			var values = Arrays.stream(invalid.getType().getRawClass().getEnumConstants())
					.map(Object::toString)
					.collect(Collectors.joining(", "));
			return badField(exception, fieldOf(invalid), "must be one of " + values, headers, status, request);
		}
		return super.handleHttpMessageNotReadable(exception, headers, status, request);
	}

	private ResponseEntity<Object> badField(Exception exception, String field, String message,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request content.");
		problem.setProperty("errors", List.of(new FieldError(field, message)));
		return handleExceptionInternal(exception, problem, headers, status, request);
	}

	private static String fieldOf(JsonMappingException exception) {
		return exception.getPath().getLast().getFieldName();
	}

	private static Object maxOf(org.springframework.validation.FieldError error) {
		return error.unwrap(ConstraintViolation.class).getConstraintDescriptor().getAttributes().get("max");
	}

	@ExceptionHandler(ConstraintViolationException.class)
	ProblemDetail handleConstraintViolation(ConstraintViolationException exception) {
		var errors = exception.getConstraintViolations().stream()
				.map(violation -> new FieldError(lastNodeOf(violation.getPropertyPath()), violation.getMessage()))
				.toList();
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request content.");
		problem.setProperty("errors", errors);
		return problem;
	}

	private static String lastNodeOf(Path path) {
		String name = null;
		for (var node : path) {
			name = node.getName();
		}
		return name;
	}

	@ExceptionHandler(UserNameAlreadyTakenException.class)
	ProblemDetail handleUserNameAlreadyTaken() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "User name is already taken");
	}

	@ExceptionHandler(UserIsMinorException.class)
	ProblemDetail handleUserIsMinor() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, "User must be an adult");
	}

	@ExceptionHandler(UserDoesNotLiveInFranceException.class)
	ProblemDetail handleUserDoesNotLiveInFrance() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, "User must live in France");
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
