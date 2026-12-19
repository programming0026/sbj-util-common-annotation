package io.github.programming0026.juniverse.common.util;

import io.github.programming0026.juniverse.common.autoconfigure.Benchmark;
import io.github.programming0026.juniverse.common.autoconfigure.EnableSwagger;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotationAttributes;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Map;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the resolution of placeholders in annotation attributes.
 */
class AnnotationPlaceholderResolverTest {

	private static final UnaryOperator<String> UPPER = text -> text.replace("${name}", "VALUE");

	@Retention(RetentionPolicy.RUNTIME)
	@interface Inner {
		String text() default "";
	}

	@Retention(RetentionPolicy.RUNTIME)
	@interface Outer {
		String text() default "";

		String[] texts() default {};

		int number() default 7;

		Inner inner() default @Inner;

		Inner[] inners() default {};
	}

	@Outer(text = "a-${name}", texts = {"${name}", "plain"}, number = 3,
			inner = @Inner(text = "${name}!"), inners = {@Inner(text = "x${name}")})
	static class Annotated {
	}

	@Benchmark(excludeMethods = {"${name}"})
	static class Benchmarked {
	}

	@EnableSwagger(title = "${name}")
	static class Swagger {
	}

	/**
	 * Resolves every text attribute, including arrays.
	 */
	@Test
	void resolvesAllTextAttributes() {
		Outer resolved = AnnotationPlaceholderResolver.resolve(Annotated.class.getAnnotation(Outer.class), UPPER);

		assertThat(resolved.text()).isEqualTo("a-VALUE");
		assertThat(resolved.texts()).containsExactly("VALUE", "plain");
		assertThat(resolved.number()).isEqualTo(3);
		assertThat(resolved.inner().text()).isEqualTo("VALUE!");
		assertThat(resolved.inners()).hasSize(1);
		assertThat(resolved.inners()[0].text()).isEqualTo("xVALUE");
	}

	/**
	 * Resolves the placeholders of the annotations of the library.
	 */
	@Test
	void resolvesAppAnnotations() {
		Benchmark benchmark = AnnotationPlaceholderResolver.resolve(Benchmarked.class.getAnnotation(Benchmark.class), UPPER);
		EnableSwagger swagger = AnnotationPlaceholderResolver.resolve(Swagger.class.getAnnotation(EnableSwagger.class), UPPER);

		assertThat(benchmark.excludeMethods()).containsExactly("VALUE");
		assertThat(benchmark.includeMemory()).isTrue();
		assertThat(swagger.title()).isEqualTo("VALUE");
		assertThat(swagger.version()).isEqualTo("1.0.0");
	}

	/**
	 * Resolves the placeholders of the attributes map, nested annotations included.
	 */
	@Test
	void resolvesAnnotationAttributesMap() {
		AnnotationAttributes nested = new AnnotationAttributes(Map.of("text", "${name}"));
		AnnotationAttributes attributes = new AnnotationAttributes();
		attributes.put("text", "${name}");
		attributes.put("texts", new String[] {"${name}", "z"});
		attributes.put("number", 4);
		attributes.put("nested", nested);
		attributes.put("nestedArray", new AnnotationAttributes[] {nested, null});

		AnnotationAttributes resolved = AnnotationPlaceholderResolver.resolve(attributes, UPPER);

		assertThat(resolved.getString("text")).isEqualTo("VALUE");
		assertThat(resolved.getStringArray("texts")).containsExactly("VALUE", "z");
		assertThat((Object) resolved.get("number")).isEqualTo(4);
		assertThat(((AnnotationAttributes) resolved.get("nested")).getString("text")).isEqualTo("VALUE");
		AnnotationAttributes[] array = (AnnotationAttributes[]) resolved.get("nestedArray");
		assertThat(array[0].getString("text")).isEqualTo("VALUE");
		assertThat(array[1]).isNull();
		assertThat(attributes.getString("text")).isEqualTo("${name}");
	}
}
