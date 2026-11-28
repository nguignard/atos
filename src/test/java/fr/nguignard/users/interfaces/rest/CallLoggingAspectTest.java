package fr.nguignard.users.interfaces.rest;

import java.time.LocalDate;

import fr.nguignard.users.application.UserNotFoundException;
import fr.nguignard.users.interfaces.rest.model.Gender;
import fr.nguignard.users.interfaces.rest.model.UserCreationRequest;
import fr.nguignard.users.interfaces.rest.model.UserResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class CallLoggingAspectTest {

	private final SampleController controller = withAspect(new SampleController());

	@Test
	void logCall_shouldLogMethodAndDuration_whenAControllerIsCalled(CapturedOutput output) {
		controller.hello();

		assertThat(output).containsPattern("SampleController\\.hello\\b.* in \\d+ ms");
	}

	@Test
	void logCall_shouldLogFieldNamesWithMaskedValues_whenAUserIsRegistered(CapturedOutput output) {
		var request = new UserCreationRequest("alice", LocalDate.of(2000, 1, 31), "FR")
				.phoneNumber("+33612345678")
				.gender(Gender.FEMALE);

		controller.register(request);

		assertThat(lineOf(output, "SampleController.register"))
				.contains("userName=***", "birthdate=***", "country=***", "phoneNumber=***", "gender=***")
				.contains("id=42", "status=201")
				.doesNotContain("alice", "2000-01-31", "FR", "+33612345678", "FEMALE");
	}

	@Test
	void logCall_shouldShowAbsentOptionalFieldsAsNull_whenTheyAreNotGiven(CapturedOutput output) {
		var request = new UserCreationRequest("alice", LocalDate.of(2000, 1, 31), "FR");

		controller.register(request);

		assertThat(lineOf(output, "SampleController.register"))
				.contains("phoneNumber=null", "gender=null");
	}

	@Test
	void logCall_shouldLogTheIdInClear_whenAUserIsRead(CapturedOutput output) {
		controller.getUser(7L);

		assertThat(lineOf(output, "SampleController.getUser"))
				.contains("id=7", "status=200", "userName=***")
				.doesNotContain("bob");
	}

	@Test
	void logCall_shouldLogTheExceptionAndDuration_whenTheControllerThrows(CapturedOutput output) {
		assertThatThrownBy(() -> controller.find(9L)).isInstanceOf(UserNotFoundException.class);

		assertThat(lineOf(output, "SampleController.find"))
				.contains("id=9", "UserNotFoundException")
				.containsPattern(" in \\d+ ms");
	}

	@Test
	void logCall_shouldNotLogTheExceptionMessage_whenItMayHoldPersonalData(CapturedOutput output) {
		assertThatThrownBy(() -> controller.fail()).isInstanceOf(IllegalStateException.class);

		assertThat(lineOf(output, "SampleController.fail"))
				.contains("IllegalStateException")
				.doesNotContain("alice");
	}

	private static String lineOf(CapturedOutput output, String call) {
		return output.getOut().lines()
				.filter(line -> line.contains(call))
				.findFirst()
				.orElseThrow(() -> new AssertionError("No log line for " + call));
	}

	private static SampleController withAspect(SampleController target) {
		var factory = new AspectJProxyFactory(target);
		factory.setProxyTargetClass(true);
		factory.addAspect(new CallLoggingAspect());
		return factory.getProxy();
	}

	@RestController
	static class SampleController {

		public String hello() {
			return "hello";
		}

		public ResponseEntity<UserResponse> register(UserCreationRequest request) {
			var user = new UserResponse(42L, request.getUserName(), request.getBirthdate(), request.getCountry())
					.phoneNumber(request.getPhoneNumber())
					.gender(request.getGender());
			return ResponseEntity.status(HttpStatus.CREATED).body(user);
		}

		public ResponseEntity<UserResponse> getUser(Long id) {
			return ResponseEntity.ok(new UserResponse(id, "bob", LocalDate.of(1990, 5, 2), "FR"));
		}

		public ResponseEntity<UserResponse> find(Long id) {
			throw new UserNotFoundException();
		}

		public void fail() {
			throw new IllegalStateException("alice is not allowed");
		}
	}
}
