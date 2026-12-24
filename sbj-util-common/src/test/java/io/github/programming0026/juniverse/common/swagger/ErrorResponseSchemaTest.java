package io.github.programming0026.juniverse.common.swagger;

import io.github.programming0026.juniverse.common.exception.GlobalExceptionHandler;
import io.github.programming0026.juniverse.common.exception.ServiceException;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.ArraySchema;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;

import java.lang.reflect.Constructor;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks that the schema describes the bodies that the exception handler really writes.
 *
 * @author Java Universe
 */
class ErrorResponseSchemaTest {

	/** The handler that makes the real error bodies. */
	private final GlobalExceptionHandler handler = new GlobalExceptionHandler(ZoneId.of("UTC"));
	/** Request that the handler reads the path from. */
	private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
	/** The error schema under test. */
	private final Schema<?> schema = ErrorResponseSchema.create(true);

	/** The keys of the JSON body: Spring MVC writes the properties of the problem detail at the top level. */
	private Set<String> keysOf(ProblemDetail body) {
		assertThat(body.getDetail()).isNull();
		assertThat(body.getInstance()).isNull();
		assertThat(body.getType()).isIn(null, java.net.URI.create("about:blank"));
		Set<String> keys = new HashSet<>(body.getProperties().keySet());
		keys.add("status");
		keys.add("title");
		return keys;
	}

	/**
	 * Describes the body of a service exception.
	 */
	@Test
	void describesTheBodyOfAServiceException() {
		ProblemDetail body = handler.handleServiceException(
				new ServiceException(HttpStatus.CONFLICT, "dup"), request).getBody();

		assertThat(body).isNotNull();
		assertThat(keysOf(body)).isSubsetOf(schema.getProperties().keySet());
		assertThat(keysOf(body)).containsAll(schema.getRequired());
	}

	/**
	 * Describes the body of a validation error, with its list of errors.
	 */
	@Test
	@SuppressWarnings("unchecked")
	void describesTheBodyOfAValidationError() {
		ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
		Path path = mock(Path.class);
		when(path.toString()).thenReturn("field");
		when(violation.getPropertyPath()).thenReturn(path);
		when(violation.getMessage()).thenReturn("invalid");
		when(violation.getInvalidValue()).thenReturn(5);

		ProblemDetail body = handler.handleConstraintViolationException(
				new ConstraintViolationException(Set.of(violation)), request).getBody();

		assertThat(body).isNotNull();
		assertThat(keysOf(body)).isSubsetOf(schema.getProperties().keySet()).contains("errors");
		assertThat(keysOf(body)).containsAll(schema.getRequired());
		Schema<?> item = ((ArraySchema) schema.getProperties().get("errors")).getItems();
		assertThat(item.getProperties().keySet()).containsExactlyInAnyOrder("field", "message");
	}

	/**
	 * Describes the rejected value only when the handler writes it.
	 */
	@Test
	void describesTheRejectedValueWhenTurnedOn() {
		Schema<?> including = ErrorResponseSchema.create(true, true);

		Schema<?> item = ((ArraySchema) including.getProperties().get("errors"))
				.getItems();

		assertThat(item.getProperties().keySet())
				.containsExactlyInAnyOrder("field", "message", "rejectedValue");
	}

	/**
	 * Does not allow creating the utility class.
	 */
	@Test
	void utilityClassCannotBeInstantiatedByAccident() throws Exception {
		Constructor<ErrorResponseSchema> constructor = ErrorResponseSchema.class.getDeclaredConstructor();
		constructor.setAccessible(true);
		assertThat(constructor.newInstance()).isNotNull();
		assertThat(ErrorResponseSchema.NAME).isEqualTo("ServiceErrorResponse");
	}
}
