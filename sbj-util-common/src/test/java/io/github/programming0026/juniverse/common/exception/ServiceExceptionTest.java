package io.github.programming0026.juniverse.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the service exception and its validation error.
 *
 * @author Java Universe
 */
class ServiceExceptionTest {

	/**
	 * Keeps the status and the message.
	 */
	@Test
	void keepsStatusAndMessage() {
		ServiceException ex = new ServiceException(HttpStatus.NOT_FOUND, "missing");
		assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
		assertThat(ex.getMessage()).isEqualTo("missing");
	}

	/**
	 * Keeps the cause.
	 */
	@Test
	void keepsCause() {
		Throwable cause = new IllegalStateException("boom");
		ServiceException withMessage = new ServiceException(HttpStatus.BAD_GATEWAY, "bad", cause);
		ServiceException onlyCause = new ServiceException(HttpStatus.BAD_GATEWAY, cause);
		assertThat(withMessage.getCause()).isSameAs(cause);
		assertThat(onlyCause.getCause()).isSameAs(cause);
		assertThat(onlyCause.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
	}

	/**
	 * Compares the validation errors by their values.
	 */
	@Test
	void validationErrorIsAValueObject() {
		ValidationError a = new ValidationError("f", "m", 1);
		ValidationError b = new ValidationError("f", "m", 1);
		assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
		assertThat(a.field()).isEqualTo("f");
		assertThat(a.message()).isEqualTo("m");
		assertThat(a.rejectedValue()).isEqualTo(1);
		assertThat(a.toString()).contains("f");
	}

	/**
	 * Creates the configuration without arguments.
	 */
	@Test
	void exceptionConfigCanBeCreated() {
		assertThat(new ExceptionConfig()).isNotNull();
	}
}
