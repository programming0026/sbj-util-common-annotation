package io.github.programming0026.juniverse.common.exception;

import io.github.programming0026.juniverse.common.util.Constants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.Temporal;
import java.util.List;
import java.util.Optional;

/**
 * The Class GlobalExceptionHandler.
 *
 * @author Java Universe
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** The message of a value that cannot be converted, since the one of Spring repeats the value. */
	private static final String INVALID_VALUE = "invalid value";

	/** The time zone used for the timestamp of the errors. */
	private final ZoneId zoneId;

	/** Whether the timestamp includes the offset of the time zone. */
	private final boolean timestampWithOffset;

	/** Whether the validation errors include the rejected value. */
	private final boolean includeRejectedValue;


	/**
	 * Instantiates a new global exception handler whose timestamps include the offset.
	 *
	 * @param zoneId the time zone used for the timestamp of the errors
	 */
	public GlobalExceptionHandler(ZoneId zoneId) {
		this(zoneId, true);
	}

	/**
	 * Instantiates a new global exception handler that leaves out the rejected values.
	 *
	 * @param zoneId the time zone used for the timestamp of the errors
	 * @param timestampWithOffset true to write an {@code OffsetDateTime}, false to write a {@code LocalDateTime}
	 */
	public GlobalExceptionHandler(ZoneId zoneId, boolean timestampWithOffset) {
		this(zoneId, timestampWithOffset, false);
	}

	/**
	 * Instantiates a new global exception handler.
	 *
	 * @param zoneId the time zone used for the timestamp of the errors
	 * @param timestampWithOffset true to write an {@code OffsetDateTime}, false to write a {@code LocalDateTime}
	 * @param includeRejectedValue true to include the rejected value in the validation errors
	 */
	public GlobalExceptionHandler(ZoneId zoneId, boolean timestampWithOffset, boolean includeRejectedValue) {
		this.zoneId = zoneId;
		this.timestampWithOffset = timestampWithOffset;
		this.includeRejectedValue = includeRejectedValue;
	}

	/**
	 * Handle service exception.
	 *
	 * @param ex the ex
	 * @param request the request
	 * @return the response entity
	 */
	@ExceptionHandler(ServiceException.class)
	public ResponseEntity<ProblemDetail> handleServiceException(
			ServiceException ex,
			HttpServletRequest request) {
		LOG.error("ServiceException: {}", ex.getMessage());
		ProblemDetail error = buildError(ex.getStatusCode(), ex.getMessage(), request);
		return ResponseEntity.status(ex.getStatusCode()).body(error);
	}

	/**
	 * Handle validation exception.
	 *
	 * @param ex the ex
	 * @param request the request
	 * @return the response entity
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ProblemDetail> handleValidationException(
			MethodArgumentNotValidException ex,
			HttpServletRequest request) {

		List<String> rejected = ex.getBindingResult().getAllErrors().stream().map(this::describe).toList();
		LOG.error("ValidationException: {}",  rejected);

		List<ValidationError> validationErrors = ex.getBindingResult()
				.getFieldErrors()
				.stream()
				.map(error -> new ValidationError(
						error.getField(),
						error.isBindingFailure() ? INVALID_VALUE : error.getDefaultMessage(),
						exposed(error.getRejectedValue())
				))
				.toList();

		ProblemDetail error = buildError(HttpStatus.BAD_REQUEST, "Validation Failed",
				"The data provided is invalid.", request);
		error.setProperty("errors", validationErrors);
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
	}

	/**
	 * Handle constraint violation exception.
	 *
	 * @param ex the ex
	 * @param request the request
	 * @return the response entity
	 */
	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ProblemDetail> handleConstraintViolationException(
			ConstraintViolationException ex,
			HttpServletRequest request) {

		LOG.error("ConstraintViolationException: {}", ex.getMessage());

		List<ValidationError> validationErrors = ex.getConstraintViolations()
				.stream()
				.map(violation -> new ValidationError(
						violation.getPropertyPath().toString(),
						violation.getMessage(),
						exposed(violation.getInvalidValue())
				))
				.toList();

		ProblemDetail error = buildError(HttpStatus.BAD_REQUEST, "Constraint Violation",
				"Violation of validation restrictions", request);
		error.setProperty("errors", validationErrors);
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
	}

	/**
	 * Handle type mismatch exception.
	 *
	 * @param ex the ex
	 * @param request the request
	 * @return the response entity
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ProblemDetail> handleTypeMismatchException(
			MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {

		LOG.error("TypeMismatchException: {}", ex.getMessage());

		String message = String.format("The parameter '%s' must be of type %s",
				ex.getName(),
				ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");

		ProblemDetail error = buildError(HttpStatus.BAD_REQUEST, message, request);
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
	}

	/**
	 * Handle a request body that cannot be read, for example malformed JSON.
	 *
	 * @param ex the ex
	 * @param request the request
	 * @return the response entity
	 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ProblemDetail> handleUnreadableMessage(
			HttpMessageNotReadableException ex,
			HttpServletRequest request) {

		LOG.warn("Unreadable request body: {}", ex.getMessage());
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(buildError(HttpStatus.BAD_REQUEST,
						"The request body is missing or malformed", request));
	}

	/**
	 * Handle an asynchronous request whose result did not arrive in time. It is a timeout of the service and
	 * not an unexpected error, so it is answered with a 503, as Spring MVC does, and it is logged as a warning.
	 *
	 * @param ex the ex
	 * @param request the request
	 * @return the response entity
	 */
	@ExceptionHandler(AsyncRequestTimeoutException.class)
	public ResponseEntity<ProblemDetail> handleAsyncTimeout(
			AsyncRequestTimeoutException ex,
			HttpServletRequest request) {

		LOG.warn("Asynchronous request timed out: {}", request.getRequestURI());
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(buildError(HttpStatus.SERVICE_UNAVAILABLE,
						"The service did not answer in time", request));
	}

	/**
	 * Handle exception. Exceptions that already carry an HTTP status (for example 404 or 405
	 * raised by Spring MVC) keep that status; any other exception is reported as a 500.
	 *
	 * @param ex the ex
	 * @param request the request
	 * @return the response entity
	 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleException(
			Exception ex,
			HttpServletRequest request) {

		if (ex instanceof ErrorResponse errorResponse) {
			HttpStatus status = HttpStatus.resolve(errorResponse.getStatusCode().value());
			if (status != null && status.is4xxClientError()) {
				LOG.warn("Request error: {}", ex.getMessage());
				String detail = errorResponse.getBody().getDetail();
				String message = detail != null ? detail : status.getReasonPhrase();
				return ResponseEntity.status(status).headers(errorResponse.getHeaders())
						.body(buildError(status, message, request));
			}
		}
		LOG.error("Unexpected error", ex);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(buildError(HttpStatus.INTERNAL_SERVER_ERROR,
						"An internal server error has occurred", request));
	}

	/**
	 * Builds the standard error body, using the reason phrase of the status as error name.
	 *
	 * @param status the HTTP status
	 * @param message the message
	 * @param request the request
	 * @return the problem detail
	 */
	private ProblemDetail buildError(HttpStatus status, String message, HttpServletRequest request) {
		return buildError(status, status.getReasonPhrase(), message, request);
	}

	/**
	 * Builds the standard error body.
	 *
	 * @param status the HTTP status
	 * @param errorName the short name of the error
	 * @param message the message
	 * @param request the request
	 * @return the problem detail
	 */
	private ProblemDetail buildError(HttpStatus status, String errorName, String message,
			HttpServletRequest request) {
		ProblemDetail error = ProblemDetail.forStatus(status);
		error.setProperty("timestamp", timestamp());
		error.setProperty("error", errorName);
		error.setProperty("message", message);
		error.setProperty("path", request.getRequestURI());
		error.setProperty("trace", getTrace());
		return error;
	}

	/**
	 * Whether the timestamp of the errors includes the offset of the time zone.
	 *
	 * @return true if the timestamp is an {@code OffsetDateTime}
	 */
	public boolean isTimestampWithOffset() {
		return timestampWithOffset;
	}

	/**
	 * Whether the validation errors include the rejected value.
	 *
	 * @return true if the rejected value is included
	 */
	public boolean isIncludeRejectedValue() {
		return includeRejectedValue;
	}

	/**
	 * Gives the rejected value only when it can be exposed.
	 *
	 * @param value the rejected value
	 * @return the value, or null when it must be left out
	 */
	private Object exposed(Object value) {
		return includeRejectedValue ? value : null;
	}

	/**
	 * Describes a validation error for the log, without its value.
	 *
	 * @param error the validation error
	 * @return the field, or the object when the error is not of one field, and the code of the constraint
	 */
	private String describe(ObjectError error) {
		String name = error instanceof FieldError fieldError ? fieldError.getField() : error.getObjectName();
		return name + ": " + error.getCode();
	}


	/**
	 * Current time in the configured time zone, with or without its offset.
	 *
	 * @return the timestamp
	 */
	private Temporal timestamp() {
		return timestampWithOffset ? OffsetDateTime.now(zoneId) : LocalDateTime.now(zoneId);
	}

	/**
	 * Get trace.
	 *
	 * @return The string
	 */
	private String getTrace() {
		return Optional.ofNullable(MDC.get(Constants.TRACE_TX))
				.orElse("");
	}
}
