package fr.nguignard.users.interfaces.rest;

import java.time.Duration;
import java.util.Arrays;
import java.util.stream.IntStream;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import static java.util.stream.Collectors.joining;

@Aspect
@Component
class CallLoggingAspect {

	private static final Logger log = LoggerFactory.getLogger(CallLoggingAspect.class);

	// Allow list: only identifiers are logged in clear. Any other value is personal data (GDPR) and is masked.
	private static final String IDENTIFIER = "id";
	private static final String MASK = "***";

	@Around("@within(org.springframework.web.bind.annotation.RestController)")
	public Object logCall(ProceedingJoinPoint call) throws Throwable {
		var start = System.nanoTime();
		try {
			var result = call.proceed();
			log.info("{} in=[{}] {} in {} ms", method(call), inputs(call), output(result), millisSince(start));
			return result;
		} catch (Throwable failure) {
			// The exception type only: its message may hold personal data.
			log.info("{} in=[{}] threw {} in {} ms", method(call), inputs(call),
					failure.getClass().getSimpleName(), millisSince(start));
			throw failure;
		}
	}

	private static String method(ProceedingJoinPoint call) {
		return call.getSignature().getDeclaringType().getSimpleName() + "." + call.getSignature().getName();
	}

	private static long millisSince(long start) {
		return Duration.ofNanos(System.nanoTime() - start).toMillis();
	}

	private static String inputs(ProceedingJoinPoint call) {
		var names = ((MethodSignature) call.getSignature()).getParameterNames();
		var values = call.getArgs();
		return IntStream.range(0, values.length)
				.mapToObj(i -> field(names[i], values[i]))
				.collect(joining(", "));
	}

	private static String output(Object result) {
		if (result instanceof ResponseEntity<?> response) {
			return "out=[" + properties(response.getBody()) + "] status=" + response.getStatusCode().value();
		}
		return field("out", result);
	}

	private static String field(String name, Object value) {
		if (value == null) {
			return name + "=null";
		}
		if (IDENTIFIER.equals(name)) {
			return name + "=" + value;
		}
		if (BeanUtils.isSimpleValueType(value.getClass())) {
			return name + "=" + MASK;
		}
		return name + "=[" + properties(value) + "]";
	}

	private static String properties(Object bean) {
		if (bean == null) {
			return "";
		}

		var wrapper = new BeanWrapperImpl(bean);
		return Arrays.stream(wrapper.getPropertyDescriptors())
				.filter(property -> property.getReadMethod() != null && !"class".equals(property.getName()))
				.map(property -> field(property.getName(), wrapper.getPropertyValue(property.getName())))
				.collect(joining(", "));
	}
}
