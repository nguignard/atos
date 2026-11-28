package fr.nguignard.users.interfaces.rest;

import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.method.HandlerMethod;

// One line per call with references only (route, status, id, field names), never a value:
// no personal data (GDPR) and no text from the client (log forging).
@Aspect
@Component
class CallLoggingAspect {

	private static final Logger log = LoggerFactory.getLogger(CallLoggingAspect.class);

	private static final String IDENTIFIER = "id";

	private static final String START_ATTRIBUTE = CallLoggingAspect.class.getName() + ".start";

	// Order of the arguments of HandlerExceptionResolver.resolveException.
	private static final int REQUEST_ARG = 0;

	private static final int RESPONSE_ARG = 1;

	private static final int HANDLER_ARG = 2;

	@Around("@within(org.springframework.web.bind.annotation.RestController)")
	public Object logCall(ProceedingJoinPoint call) throws Throwable {
		var start = System.nanoTime();
		Optional.ofNullable(RequestContextHolder.getRequestAttributes())
				.ifPresent(request -> request.setAttribute(START_ATTRIBUTE, start, RequestAttributes.SCOPE_REQUEST));
		try {
			var result = call.proceed();
			log.info(line(call, status(result), start, id(call, result)));
			return result;
		} catch (Throwable failure) {
			// The exception type only: its message may hold personal data.
			log.info(line(call, " threw " + failure.getClass().getSimpleName(), start, id(call, null)));
			throw failure;
		}
	}

	// Every refused call goes through Spring's exception resolver, even a malformed input (400)
	// that never reaches the controller. The advice's own handleException is final: no proxy can wrap it.
	@Around("execution(* org.springframework.web.servlet.HandlerExceptionResolver.resolveException(..))"
			+ " && target(org.springframework.web.servlet.handler.HandlerExceptionResolverComposite)")
	public Object logRefusedCall(ProceedingJoinPoint resolution) throws Throwable {
		var start = startOfTheCall(resolution, System.nanoTime());
		var result = resolution.proceed();
		if (resolution.getArgs()[RESPONSE_ARG] instanceof HttpServletResponse response
				&& resolution.getArgs()[HANDLER_ARG] instanceof HandlerMethod handler) {
			log.info(route(handler.getMethod()) + " -> " + response.getStatus() + " in " + millisSince(start) + " ms ("
					+ handler.getBeanType().getSimpleName() + "." + handler.getMethod().getName() + ")");
		}
		return result;
	}

	// A malformed input (400) never reaches the controller: then the resolver start is kept.
	private static long startOfTheCall(ProceedingJoinPoint resolution, long resolverStart) {
		return resolution.getArgs()[REQUEST_ARG] instanceof HttpServletRequest request
				&& request.getAttribute(START_ATTRIBUTE) instanceof Long start ? start : resolverStart;
	}

	private static String line(ProceedingJoinPoint call, String outcome, long start, String id) {
		return route(signature(call).getMethod()) + outcome + " in " + millisSince(start) + " ms" + id + fields(call)
				+ " (" + handler(call) + ")";
	}

	private static String route(Method method) {
		var mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
		return Optional.ofNullable(mapping)
				.map(found -> String.join(",", Arrays.stream(found.method()).map(Enum::name).toList())
						+ " " + String.join(",", found.path()))
				.orElse("?");
	}

	private static String status(Object result) {
		return result instanceof ResponseEntity<?> response ? " -> " + response.getStatusCode().value() : "";
	}

	private static String id(ProceedingJoinPoint call, Object result) {
		var names = signature(call).getParameterNames();
		var args = call.getArgs();
		var fromArguments = IntStream.range(0, args.length)
				.filter(i -> IDENTIFIER.equals(names[i]) && args[i] != null)
				.mapToObj(i -> args[i]);
		var fromBody = Stream.ofNullable(result instanceof ResponseEntity<?> response ? response.getBody() : null)
				.map(BeanWrapperImpl::new)
				.filter(body -> body.isReadableProperty(IDENTIFIER))
				.map(body -> body.getPropertyValue(IDENTIFIER));
		return Stream.concat(fromArguments, fromBody)
				.findFirst()
				.map(id -> " id=" + id)
				.orElse("");
	}

	private static String fields(ProceedingJoinPoint call) {
		var provided = Arrays.stream(call.getArgs())
				.filter(arg -> arg != null && !BeanUtils.isSimpleValueType(arg.getClass()))
				.flatMap(CallLoggingAspect::providedFields)
				.toList();
		return provided.isEmpty() ? "" : " fields=" + provided;
	}

	private static Stream<String> providedFields(Object request) {
		var bean = new BeanWrapperImpl(request);
		return Arrays.stream(bean.getPropertyDescriptors())
				.map(PropertyDescriptor::getName)
				.filter(name -> !"class".equals(name) && bean.isReadableProperty(name))
				.filter(name -> bean.getPropertyValue(name) != null);
	}

	private static String handler(ProceedingJoinPoint call) {
		return call.getSignature().getDeclaringType().getSimpleName() + "." + call.getSignature().getName();
	}

	private static MethodSignature signature(ProceedingJoinPoint call) {
		return (MethodSignature) call.getSignature();
	}

	private static long millisSince(long start) {
		return Duration.ofNanos(System.nanoTime() - start).toMillis();
	}
}
