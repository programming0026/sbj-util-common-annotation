package io.github.programming0026.juniverse.common.exception;

import io.github.programming0026.juniverse.common.util.Constants;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests of the translation of exceptions into problem detail responses.
 *
 * @author Java Universe
 */
class GlobalExceptionHandlerTest {

	/** The handler under test, with the time zone of Mexico City. */
	private final GlobalExceptionHandler handler = new GlobalExceptionHandler(ZoneId.of("America/Mexico_City"));
	/** Request that the handler reads the path from. */
	private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");

	/**
	 * Leaves the MDC empty after each test.
	 */
	@AfterEach
	void cleanMdc() {
		MDC.clear();
	}

	/**
	 * Gives the extra properties of the problem detail of a response.
	 */
	private static Map<String, Object> props(ResponseEntity<ProblemDetail> response) {
		assertThat(response.getBody()).isNotNull();
		return response.getBody().getProperties();
	}

	/**
	 * Builds the response of a service exception, with its status and trace id.
	 */
	@Test
	void handlesServiceExceptionWithTrace() {
		MDC.put(Constants.TRACE_TX, "tx-1");
		ResponseEntity<ProblemDetail> response =
				handler.handleServiceException(new ServiceException(HttpStatus.CONFLICT, "dup"), request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(props(response))
				.containsEntry("message", "dup")
				.containsEntry("path", "/api/test")
				.containsEntry("trace", "tx-1")
				.containsEntry("error", "Conflict")
				.containsKey("timestamp");
	}

	/**
	 * Writes the timestamp in the configured time zone.
	 */
	@Test
	void timestampUsesConfiguredTimeZone() {
		ResponseEntity<ProblemDetail> response =
				handler.handleServiceException(new ServiceException(HttpStatus.CONFLICT, "dup"), request);

		OffsetDateTime timestamp = (OffsetDateTime) props(response).get("timestamp");
		assertThat(timestamp.getOffset()).isEqualTo(ZoneId.of("America/Mexico_City").getRules().getOffset(timestamp.toInstant()));

		ResponseEntity<ProblemDetail> utc = new GlobalExceptionHandler(ZoneId.of("UTC"))
				.handleServiceException(new ServiceException(HttpStatus.CONFLICT, "dup"), request);
		assertThat(((OffsetDateTime) props(utc).get("timestamp")).getOffset().getTotalSeconds()).isZero();
	}

	/**
	 * Writes the timestamp without offset when the option is turned off.
	 */
	@Test
	void timestampCanBeALocalDateTimeWithoutOffset() {
		GlobalExceptionHandler local = new GlobalExceptionHandler(ZoneId.of("Asia/Tokyo"), false);

		ResponseEntity<ProblemDetail> response =
				local.handleServiceException(new ServiceException(HttpStatus.CONFLICT, "dup"), request);

		Object timestamp = props(response).get("timestamp");
		assertThat(timestamp).isInstanceOf(LocalDateTime.class);
		// The timestamp is written in the zone of the handler, so it is compared with the time there
		assertThat((LocalDateTime) timestamp)
				.isCloseTo(LocalDateTime.now(ZoneId.of("Asia/Tokyo")), within(1, ChronoUnit.MINUTES));
	}

	/**
	 * Uses an empty trace id when the MDC has no value.
	 */
	@Test
	void traceIsEmptyWhenMdcHasNoValue() {
		ResponseEntity<ProblemDetail> response =
				handler.handleServiceException(new ServiceException(HttpStatus.CONFLICT, "dup"), request);
		assertThat(props(response)).containsEntry("trace", "");
	}

	/**
	 * Lists every invalid field of a request body that fails validation.
	 */
	@Test
	void handlesMethodArgumentNotValid() throws Exception {
		BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "target");
		binding.addError(new FieldError("target", "name", "bad", false, null, null, "must not be blank"));
		MethodParameter parameter = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);
		MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, binding);

		ResponseEntity<ProblemDetail> response = handler.handleValidationException(ex, request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(props(response)).containsEntry("error", "Validation Failed");
		@SuppressWarnings("unchecked")
		List<ValidationError> errors = (List<ValidationError>) props(response).get("errors");
		assertThat(errors).containsExactly(new ValidationError("name", "must not be blank", null));
	}

	/**
	 * Lists the violated constraints of a validated parameter.
	 */
	@Test
	@SuppressWarnings("unchecked")
	void handlesConstraintViolation() {
		ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
		Path path = mock(Path.class);
		when(path.toString()).thenReturn("field");
		when(violation.getPropertyPath()).thenReturn(path);
		when(violation.getMessage()).thenReturn("invalid");
		when(violation.getInvalidValue()).thenReturn(5);

		ResponseEntity<ProblemDetail> response = handler.handleConstraintViolationException(
				new ConstraintViolationException(Set.of(violation)), request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(props(response)).containsEntry("error", "Constraint Violation");
		List<ValidationError> errors = (List<ValidationError>) props(response).get("errors");
		assertThat(errors).containsExactly(new ValidationError("field", "invalid", null));
	}

	/**
	 * Includes the rejected value of both kinds of validation error when the option is turned on.
	 */
	@Test
	@SuppressWarnings("unchecked")
	void includesTheRejectedValueWhenTurnedOn() throws Exception {
		GlobalExceptionHandler including = new GlobalExceptionHandler(ZoneId.of("UTC"), true, true);
		BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "target");
		binding.addError(new FieldError("target", "name", "bad", false, null, null, "must not be blank"));
		MethodParameter parameter = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);
		ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
		Path path = mock(Path.class);
		when(path.toString()).thenReturn("field");
		when(violation.getPropertyPath()).thenReturn(path);
		when(violation.getMessage()).thenReturn("invalid");
		when(violation.getInvalidValue()).thenReturn(5);

		ResponseEntity<ProblemDetail> body = including.handleValidationException(
				new MethodArgumentNotValidException(parameter, binding), request);
		ResponseEntity<ProblemDetail> constraint = including.handleConstraintViolationException(
				new ConstraintViolationException(Set.of(violation)), request);

		assertThat((List<ValidationError>) props(body).get("errors"))
				.containsExactly(new ValidationError("name", "must not be blank", "bad"));
		assertThat((List<ValidationError>) props(constraint).get("errors"))
				.containsExactly(new ValidationError("field", "invalid", 5));
	}

	/**
	 * Handles a type mismatch whether or not the required type is known.
	 */
	@Test
	void handlesTypeMismatchWithAndWithoutRequiredType() {
		MethodArgumentTypeMismatchException withType =
				new MethodArgumentTypeMismatchException("x", Integer.class, "age", null, null);
		MethodArgumentTypeMismatchException withoutType =
				new MethodArgumentTypeMismatchException("x", null, "age", null, null);

		assertThat(props(handler.handleTypeMismatchException(withType, request)))
				.containsEntry("message", "The parameter 'age' must be of type Integer");
		ResponseEntity<ProblemDetail> response = handler.handleTypeMismatchException(withoutType, request);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(props(response)).containsEntry("message", "The parameter 'age' must be of type unknown");
	}

	/**
	 * Answers a generic 500 and does not expose the message of an unexpected exception.
	 */
	@Test
	void handlesUnexpectedException() {
		ResponseEntity<ProblemDetail> response = handler.handleException(new RuntimeException("x"), request);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		assertThat(props(response)).containsEntry("message", "An internal server error has occurred");
	}

	/**
	 * Keeps the 4xx status of the exceptions raised by Spring MVC.
	 */
	@Test
	void keepsClientErrorStatusOfSpringMvcExceptions() {
		ResponseEntity<ProblemDetail> notFound = handler.handleException(
				new NoResourceFoundException(HttpMethod.GET, "/missing", "missing"), request);
		ResponseEntity<ProblemDetail> notAllowed = handler.handleException(
				new HttpRequestMethodNotSupportedException("POST", List.of("GET")), request);

		assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
		assertThat(props(notFound)).containsEntry("error", "Not Found").containsEntry("path", "/api/test");
		assertThat(notAllowed.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
		assertThat(notAllowed.getHeaders().getAllow()).contains(HttpMethod.GET);
	}

	/**
	 * Uses the reason of the status when the error response has no detail.
	 */
	@Test
	void usesStatusReasonWhenErrorResponseHasNoDetail() {
		ErrorResponseException ex = new ErrorResponseException(HttpStatus.FORBIDDEN);
		ex.getBody().setDetail(null);

		ResponseEntity<ProblemDetail> response = handler.handleException(ex, request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
		assertThat(props(response)).containsEntry("message", "Forbidden");
	}

	/**
	 * Answers 500 for the server side errors of Spring MVC, such as a bad gateway.
	 */
	@Test
	void serverSideErrorResponsesStayAs500() {
		ResponseEntity<ProblemDetail> response = handler.handleException(
				new ErrorResponseException(HttpStatus.BAD_GATEWAY), request);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
	}

	/**
	 * Answers 400 when the request body cannot be read.
	 */
	@Test
	void malformedBodyIsABadRequest() {
		ResponseEntity<ProblemDetail> response = handler.handleUnreadableMessage(
				new HttpMessageNotReadableException("bad json", new MockHttpInputMessage(new byte[0])), request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(props(response)).containsEntry("message", "The request body is missing or malformed");
	}


}
