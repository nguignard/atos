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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class CallLoggingAspectTest {

	private final SampleController controller = withAspect(new SampleController());

	@Test
	void logCall_shouldLogRouteDurationAndHandler_whenAControllerIsCalled(CapturedOutput output) {
		controller.hello();

		assertThat(lineOf(output, "(SampleController.hello)"))
				.contains("GET /samples/hello")
				.containsPattern(" in \\d+ ms");
	}

	@Test
	void logCall_shouldLogStatusIdAndFieldNamesOnly_whenAUserIsRegistered(CapturedOutput output) {
		var request = new UserCreationRequest("alice", LocalDate.of(2000, 1, 31), "FR")
				.phoneNumber("+33612345678")
				.gender(Gender.FEMALE);

		controller.register(request);

		assertThat(lineOf(output, "(SampleController.register)"))
				.contains("POST /samples -> 201", "id=42", "fields=[birthdate, country, gender, phoneNumber, userName]")
				.doesNotContain("***", "alice", "2000-01-31", "FR", "+33612345678", "FEMALE");
	}

	@Test
	void logCall_shouldLeaveAbsentOptionalFieldsOut_whenTheyAreNotGiven(CapturedOutput output) {
		var request = new UserCreationRequest("alice", LocalDate.of(2000, 1, 31), "FR");

		controller.register(request);

		assertThat(lineOf(output, "(SampleController.register)"))
				.contains("fields=[birthdate, country, userName]");
	}

	@Test
	void logCall_shouldLogTheRouteTemplateAndTheId_whenAUserIsRead(CapturedOutput output) {
		controller.getUser(7L);

		assertThat(lineOf(output, "(SampleController.getUser)"))
				.contains("GET /samples/{id} -> 200", "id=7")
				.doesNotContain("***", "bob");
	}

	@Test
	void logCall_shouldLogTheExceptionTypeAndDuration_whenTheControllerThrows(CapturedOutput output) {
		assertThatThrownBy(() -> controller.find(9L)).isInstanceOf(UserNotFoundException.class);

		assertThat(lineOf(output, "(SampleController.find)"))
				.contains("GET /samples/missing/{id} threw UserNotFoundException", "id=9")
				.containsPattern(" in \\d+ ms");
	}

	@Test
	void logCall_shouldNotLogTheExceptionMessage_whenItMayHoldPersonalData(CapturedOutput output) {
		assertThatThrownBy(() -> controller.fail()).isInstanceOf(IllegalStateException.class);

		assertThat(lineOf(output, "(SampleController.fail)"))
				.contains("threw IllegalStateException")
				.doesNotContain("alice");
	}

	private static String lineOf(CapturedOutput output, String handler) {
		return output.getOut().lines()
				.filter(line -> line.contains(handler))
				.findFirst()
				.orElseThrow(() -> new AssertionError("No log line for " + handler));
	}

	private static SampleController withAspect(SampleController target) {
		var factory = new AspectJProxyFactory(target);
		factory.setProxyTargetClass(true);
		factory.addAspect(new CallLoggingAspect());
		return factory.getProxy();
	}

	@RestController
	static class SampleController {

		@GetMapping("/samples/hello")
		public String hello() {
			return "hello";
		}

		@PostMapping("/samples")
		public ResponseEntity<UserResponse> register(UserCreationRequest request) {
			var user = new UserResponse(42L, request.getUserName(), request.getBirthdate(), request.getCountry())
					.phoneNumber(request.getPhoneNumber())
					.gender(request.getGender());
			return ResponseEntity.status(HttpStatus.CREATED).body(user);
		}

		@GetMapping("/samples/{id}")
		public ResponseEntity<UserResponse> getUser(Long id) {
			return ResponseEntity.ok(new UserResponse(id, "bob", LocalDate.of(1990, 5, 2), "FR"));
		}

		@GetMapping("/samples/missing/{id}")
		public ResponseEntity<UserResponse> find(Long id) {
			throw new UserNotFoundException();
		}

		@PostMapping("/samples/fail")
		public void fail() {
			throw new IllegalStateException("alice is not allowed");
		}
	}
}
