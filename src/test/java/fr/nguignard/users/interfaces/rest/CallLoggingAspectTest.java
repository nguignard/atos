package fr.nguignard.users.interfaces.rest;

import java.time.LocalDate;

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class CallLoggingAspectTest {

	private final SampleController controller = withAspect(new SampleController());

	@Test
	void logCall_shouldLogRouteStatusDurationIdAndFieldNamesOnly_whenTheCallSucceeds(CapturedOutput output) {
		var request = new UserCreationRequest("alice", LocalDate.of(2000, 1, 31), "FR")
				.phoneNumber("+33612345678")
				.gender(Gender.FEMALE);

		controller.register(request);

		assertThat(lineOf(output, "(SampleController.register)"))
				.contains("POST /samples -> 201", "id=42", "fields=[birthdate, country, gender, phoneNumber, userName]")
				.containsPattern(" in \\d+ ms")
				.doesNotContain("***", "alice", "2000-01-31", "FR", "+33612345678", "FEMALE");
	}

	@Test
	void logCall_shouldLogTheExceptionTypeButNotItsMessage_whenTheCallFails(CapturedOutput output) {
		assertThatThrownBy(() -> controller.fail()).isInstanceOf(IllegalStateException.class);

		assertThat(lineOf(output, "(SampleController.fail)"))
				.contains("POST /samples/fail threw IllegalStateException")
				.containsPattern(" in \\d+ ms")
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

		@PostMapping("/samples")
		public ResponseEntity<UserResponse> register(UserCreationRequest request) {
			var user = new UserResponse(42L, request.getUserName(), request.getBirthdate(), request.getCountry())
					.phoneNumber(request.getPhoneNumber())
					.gender(request.getGender());
			return ResponseEntity.status(HttpStatus.CREATED).body(user);
		}

		@PostMapping("/samples/fail")
		public void fail() {
			throw new IllegalStateException("alice is not allowed");
		}
	}
}
