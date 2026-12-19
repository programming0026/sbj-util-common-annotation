package io.github.programming0026.juniverse.common.jackson;

import io.github.programming0026.juniverse.common.autoconfigure.EnableJackson;
import org.junit.jupiter.api.Test;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests of the object mapper configuration.
 */
class JacksonConfigTest {

	@EnableJackson
	static class Defaults {
	}

	@EnableJackson(writeDatesAsTimestamps = true, failOnUnknownProperties = true,
			failOnNullForPrimitives = false, acceptEmptyStringAsNull = false)
	static class Inverted {
	}

	record Dto(String name, String nothing, LocalDate date, Optional<String> maybe) {
	}

	record Primitive(int value) {
	}

	private ObjectMapper mapper(Class<?> source) {
		JacksonConfig config = new JacksonConfig();
		config.setEnvironment(new MockEnvironment());
		config.setImportMetadata(AnnotationMetadata.introspect(source));
		return config.objectMapper();
	}

	/**
	 * Skips the null values and writes ISO dates by default.
	 */
	@Test
	void defaultsSkipNullsAndWriteIsoDates() {
		ObjectMapper mapper = mapper(Defaults.class);

		String json = mapper.writeValueAsString(new Dto("a", null, LocalDate.of(2024, 1, 2), Optional.of("x")));

		assertThat(json).contains("\"name\":\"a\"").contains("\"date\":\"2024-01-02\"")
				.contains("\"maybe\":\"x\"").doesNotContain("nothing");
		assertThat(mapper.writeValueAsString(LocalDateTime.of(2024, 1, 2, 3, 4, 5))).contains("2024-01-02T03:04:05");
	}

	/**
	 * Ignores unknown properties and rejects null primitives by default.
	 */
	@Test
	void defaultsIgnoreUnknownPropertiesAndRejectNullPrimitives() {
		ObjectMapper mapper = mapper(Defaults.class);

		assertThat(mapper.readValue("{\"value\":1,\"extra\":2}", Primitive.class).value()).isEqualTo(1);
		assertThatThrownBy(() -> mapper.readValue("{\"value\":null}", Primitive.class))
				.isInstanceOf(RuntimeException.class);
	}

	/**
	 * Applies the options when they are the opposite of the defaults.
	 */
	@Test
	void invertedOptionsAreApplied() {
		ObjectMapper mapper = mapper(Inverted.class);

		assertThat(mapper.writeValueAsString(LocalDate.of(2024, 1, 2))).startsWith("[2024");
		assertThatThrownBy(() -> mapper.readValue("{\"value\":1,\"extra\":2}", Primitive.class))
				.isInstanceOf(RuntimeException.class);
		assertThat(mapper.readValue("{\"value\":null}", Primitive.class).value()).isZero();
	}
}
