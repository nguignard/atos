package fr.nguignard.users.interfaces.rest;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
class CallLoggingAspect {

	@Around("@within(org.springframework.web.bind.annotation.RestController)")
	public Object logCall(ProceedingJoinPoint call) throws Throwable {
		return call.proceed();
	}
}
