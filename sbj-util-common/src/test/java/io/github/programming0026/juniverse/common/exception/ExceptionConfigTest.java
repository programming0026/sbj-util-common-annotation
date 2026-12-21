package io.github.programming0026.juniverse.common.exception;

import io.github.programming0026.juniverse.common.autoconfigure.EnableException;
import io.github.programming0026.juniverse.common.util.LogCapture;
import org.junit.jupiter.api.Test;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the configuration that registers the global exception handler.
 *
 * @author Java Universe
 */
class ExceptionConfigTest {

	/**
	 * Configuration whose time zone comes from a placeholder.
	 */
	@EnableException(timeZone = "${app.zone}")
	static class App {
	}

	/**
	 * Configuration that writes the timestamp in Tokyo, without offset.
	 */
	@EnableException(timeZone = "Asia/Tokyo", timestampWithOffset = false)
	static class WithoutOffset {
	}

	/**
	 * Creates the handler with the time zone resolved from the annotation.
	 */
	@Test
	void createsHandlerWithResolvedTimeZone() {
		ExceptionConfig config = new ExceptionConfig();
		config.setEnvironment(new MockEnvironment().withProperty("app.zone", "Asia/Tokyo"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));

		ProblemDetail body = config.globalExceptionHandler()
				.handleServiceException(new ServiceException(HttpStatus.CONFLICT, "dup"),
						new MockHttpServletRequest()).getBody();

		assertThat(body).isNotNull();
		OffsetDateTime timestamp = (OffsetDateTime) body.getProperties().get("timestamp");
		assertThat(timestamp.getOffset().getTotalSeconds()).isEqualTo(9 * 3600);
	}

	/**
	 * Reads from the annotation whether the timestamp has an offset.
	 */
	@Test
	void timestampWithoutOffsetIsReadFromTheAnnotation() {
		ExceptionConfig config = new ExceptionConfig();
		config.setEnvironment(new MockEnvironment());
		config.setImportMetadata(AnnotationMetadata.introspect(WithoutOffset.class));

		ProblemDetail body = config.globalExceptionHandler()
				.handleServiceException(new ServiceException(HttpStatus.CONFLICT, "dup"),
						new MockHttpServletRequest()).getBody();

		assertThat(body).isNotNull();
		assertThat(body.getProperties().get("timestamp")).isInstanceOf(java.time.LocalDateTime.class);
	}

	/**
	 * Logs one informational message when the annotation is enabled.
	 */
	@Test
	void logsThatTheAnnotationStarted() {
		ExceptionConfig config = new ExceptionConfig();
		config.setEnvironment(new MockEnvironment().withProperty("app.zone", "Asia/Tokyo"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));

		assertThat(LogCapture.infoOf(ExceptionConfig.class, config::globalExceptionHandler))
				.containsExactly("Enable exception");
	}
}
