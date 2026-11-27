package fr.nguignard.users.interfaces.rest;

import java.time.Duration;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
class CallLoggingAspect {

	private static final Logger log = LoggerFactory.getLogger(CallLoggingAspect.class);

	@Around("@within(org.springframework.web.bind.annotation.RestController)")
	public Object logCall(ProceedingJoinPoint call) throws Throwable {
		var start = System.nanoTime();
		var result = call.proceed();
		var duration = Duration.ofNanos(System.nanoTime() - start);
		log.info("{}.{} in {} ms", call.getSignature().getDeclaringType().getSimpleName(),
				call.getSignature().getName(), duration.toMillis());
		return result;
	}
}
