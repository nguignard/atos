package fr.nguignard.users.interfaces.rest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class CallLoggingAspectTest {

	@Test
	void logCall_shouldLogMethodAndDuration_whenAControllerIsCalled(CapturedOutput output) {
		var controller = withAspect(new SampleController());

		controller.hello();

		assertThat(output).containsPattern("SampleController\\.hello\\b.* in \\d+ ms");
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
	}
}
