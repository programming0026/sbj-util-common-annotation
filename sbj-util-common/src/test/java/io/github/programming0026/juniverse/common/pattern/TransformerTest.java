package io.github.programming0026.juniverse.common.pattern;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the entity to DTO transformer.
 *
 * @author Java Universe
 */
class TransformerTest {

	/** Transformer that turns a number into text, with an "n" before it. */
	private final Transformer<String, Integer> transformer = value -> "n" + value;

	/**
	 * Transforms one entity into its DTO.
	 */
	@Test
	void transformsSingleEntity() {
		assertThat(transformer.transform(1)).isEqualTo("n1");
	}

	/**
	 * Transforms a list of entities, keeping the order.
	 */
	@Test
	void transformsList() {
		assertThat(transformer.transform(List.of(1, 2))).containsExactly("n1", "n2");
	}

	/**
	 * Returns an empty list when the source list is null.
	 */
	@Test
	void nullListReturnsEmpty() {
		assertThat(transformer.transform((List<Integer>) null)).isEmpty();
	}
}
