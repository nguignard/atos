package fr.nguignard.users.interfaces.rest;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.ValueInstantiationException;

import fr.nguignard.users.application.UserDoesNotLiveInFranceException;
import fr.nguignard.users.application.UserIsMinorException;
import fr.nguignard.users.application.UserNotFoundException;
import fr.nguignard.users.interfaces.rest.model.FieldError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.validation.constraints.Min;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.jspecify.annotations.NonNull;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final String PHONE_NUMBER = "phoneNumber";
	private static final String INVALID_CONTENT = "Invalid request content.";
	private static final String POSITIVE_INTEGER = "must be a positive integer";
	private static final String ERROR_ID = "errorId";

	private static final String NOT_E164 = "must be in the E.164 format: + then the country code and the number, up to 15 digits,"
			+ " like +33612345678 or +33.6.12.34.56.78";

	private static final Map<String, String> PATTERN_MESSAGES = Map.of(
			"userName", "must not be blank",
			PHONE_NUMBER, NOT_E164);

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(
			@NonNull TypeMismatchException exception, @NonNull HttpHeaders headers,
			@NonNull HttpStatusCode status, @NonNull WebRequest request) {
		if (exception instanceof MethodArgumentTypeMismatchException mismatch) {
			return badField(exception, mismatch.getName(), POSITIVE_INTEGER, headers, status, request);
		}
		return super.handleTypeMismatch(exception, headers, status, request);
	}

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
			case "Pattern" -> PATTERN_MESSAGES.getOrDefault(error.getField(), error.getDefaultMessage());
			case "Size" -> "must be at most " + maxOf(error) + " characters";
			case "Past" -> "must be in the past";
			case null, default -> error.getDefaultMessage();
		};
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(
			@NonNull HttpMessageNotReadableException exception, @NonNull HttpHeaders headers,
			@NonNull HttpStatusCode status, @NonNull WebRequest request) {
		if (exception.getCause() instanceof MismatchedInputException invalid && invalid.getTargetType() == LocalDate.class) {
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
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, INVALID_CONTENT);
		problem.setProperty("errors", List.of(new FieldError(field, message)));
		return handleExceptionInternal(exception, problem, headers, status, request);
	}

	private static String fieldOf(DatabindException exception) {
		return exception.getPath().getLast().getPropertyName();
	}

	private static Object maxOf(org.springframework.validation.FieldError error) {
		return error.unwrap(ConstraintViolation.class).getConstraintDescriptor().getAttributes().get("max");
	}

	@ExceptionHandler(ConstraintViolationException.class)
	ProblemDetail handleConstraintViolation(ConstraintViolationException exception) {
		var errors = exception.getConstraintViolations().stream()
				.map(violation -> new FieldError(lastNodeOf(violation.getPropertyPath()), messageOf(violation)))
				.toList();
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, INVALID_CONTENT);
		problem.setProperty("errors", errors);
		return problem;
	}

	private static String messageOf(ConstraintViolation<?> violation) {
		return violation.getConstraintDescriptor().getAnnotation() instanceof Min
				? POSITIVE_INTEGER
				: violation.getMessage();
	}

	private static String lastNodeOf(Path path) {
		String name = null;
		for (var node : path) {
			name = node.getName();
		}
		return name;
	}

	@ExceptionHandler(UserIsMinorException.class)
	ProblemDetail handleUserIsMinor() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, "User must be an adult");
	}

	@ExceptionHandler(UserDoesNotLiveInFranceException.class)
	ProblemDetail handleUserDoesNotLiveInFrance() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, "User must live in France");
	}

	@ExceptionHandler(UserNotFoundException.class)
	ProblemDetail handleUserNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "User not found");
	}

	@ExceptionHandler(Exception.class)
	ProblemDetail handleUnexpected(Exception exception) {
		var errorId = UUID.randomUUID().toString();
		logger.error("Unexpected error " + errorId, withoutMessage(exception));
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
		problem.setProperty(ERROR_ID, errorId);
		return problem;
	}

	// The message of an exception can hold personal data.
	private static Throwable withoutMessage(Throwable exception) {
		var cause = exception.getCause() == null ? null : withoutMessage(exception.getCause());
		var copy = new MessagelessException(exception.getClass().getName(), cause);
		copy.setStackTrace(exception.getStackTrace());
		return copy;
	}

	private static final class MessagelessException extends RuntimeException {

		private MessagelessException(String type, Throwable cause) {
			super(type, cause);
		}
	}
}
