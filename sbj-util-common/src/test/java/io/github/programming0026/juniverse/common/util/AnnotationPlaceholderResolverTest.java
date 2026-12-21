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
 *
 * @author Java Universe
 */
class AnnotationPlaceholderResolverTest {

	/** Resolver that replaces the placeholder with VALUE. */
	private static final UnaryOperator<String> UPPER = text -> text.replace("${name}", "VALUE");

	/**
	 * Annotation with a text, which is nested in another one.
	 */
	@Retention(RetentionPolicy.RUNTIME)
	@interface Inner {
		/**
		 * The text, which may have placeholders.
		 */
		String text() default "";
	}

	/**
	 * Annotation with texts, a number and nested annotations.
	 */
	@Retention(RetentionPolicy.RUNTIME)
	@interface Outer {
		/**
		 * The text, which may have placeholders.
		 */
		String text() default "";

		/**
		 * Several texts.
		 */
		String[] texts() default {};

		/**
		 * A number, which is not text and must stay as it is.
		 */
		int number() default 7;

		/**
		 * A nested annotation.
		 */
		Inner inner() default @Inner;

		/**
		 * An array of nested annotations.
		 */
		Inner[] inners() default {};
	}

	/**
	 * Class with an {@code @Outer} that has placeholders at every level.
	 */
	@Outer(text = "a-${name}", texts = {"${name}", "plain"}, number = 3,
			inner = @Inner(text = "${name}!"), inners = {@Inner(text = "x${name}")})
	private static class Annotated {
	}

	/**
	 * Class with a placeholder in the excluded methods of {@code @Benchmark}.
	 */
	@Benchmark(excludeMethods = {"${name}"})
	private static class Benchmarked {
	}

	/**
	 * Class with a placeholder in the title of {@code @EnableSwagger}.
	 */
	@EnableSwagger(title = "${name}")
	private static class Swagger {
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
