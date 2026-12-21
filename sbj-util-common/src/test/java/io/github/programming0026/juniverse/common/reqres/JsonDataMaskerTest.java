package io.github.programming0026.juniverse.common.reqres;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the masking of fields in JSON bodies.
 *
 * @author Java Universe
 */
class JsonDataMaskerTest {

	/** The masker under test. */
	private final JsonDataMasker masker = new JsonDataMasker();

	/**
	 * Masks the given fields of a JSON text.
	 */
	private String mask(String json, String... fields) {
		return masker.hideFields(json, fields);
	}

	/**
	 * Masks strings and numbers, keeping the shape of the document.
	 */
	@Test
	void masksStringAndNumericValuesKeepingFormat() {
		String json = "{\"password\": \"secret\", \"pin\": 1234, \"ratio\": -1.5e3, \"name\": \"ana\"}";

		assertThat(mask(json, "password", "pin", "ratio"))
				.isEqualTo("{\"password\": \"********\", \"pin\": 00000000, \"ratio\": 00000000, \"name\": \"ana\"}");
	}

	/**
	 * Masks the whole string even if it has escaped quotes.
	 */
	@Test
	void masksStringsWithEscapedQuotesCompletely() {
		assertThat(mask("{\"pw\":\"ab\\\"cd\",\"x\":1}", "pw")).isEqualTo("{\"pw\":\"********\",\"x\":1}");
		assertThat(mask("{\"pw\":\"a\\\\\",\"x\":1}", "pw")).isEqualTo("{\"pw\":\"********\",\"x\":1}");
	}

	/**
	 * Masks empty strings, booleans, objects and arrays.
	 */
	@Test
	void masksEmptyStringsBooleansObjectsAndArrays() {
		String json = "{\"a\":\"\",\"b\":true,\"c\":{\"x\":[1,{\"y\":\"}\"}]},\"d\":[1,2],\"e\":null,\"keep\":1}";

		assertThat(mask(json, "a", "b", "c", "d", "e"))
				.isEqualTo("{\"a\":\"********\",\"b\":\"********\",\"c\":\"********\","
						+ "\"d\":\"********\",\"e\":null,\"keep\":1}");
	}

	/**
	 * Masks nested fields and the fields of the objects inside arrays.
	 */
	@Test
	void masksNestedFieldsAndFieldsInsideArrays() {
		String json = "{\"user\":{\"token\":\"t1\"},\"list\":[{\"token\":\"t2\"},{\"token\":3}]}";

		assertThat(mask(json, "token"))
				.isEqualTo("{\"user\":{\"token\":\"********\"},\"list\":[{\"token\":\"********\"},{\"token\":00000000}]}");
	}

	/**
	 * Matches the field names ignoring the case.
	 */
	@Test
	void matchesKeysIgnoringCase() {
		assertThat(mask("{\"Password\":\"x\"}", "password")).isEqualTo("{\"Password\":\"********\"}");
		assertThat(mask("{\"password\":\"x\"}", "PASSWORD")).isEqualTo("{\"password\":\"********\"}");
	}

	/**
	 * Does not mask a value that has the same text as a hidden field name.
	 */
	@Test
	void doesNotTouchValuesThatLookLikeKeys() {
		String json = "{\"note\":\"the \\\"password\\\": 5 is here\",\"other\":\"password\"}";
		assertThat(mask(json, "password")).isEqualTo(json);
	}

	/**
	 * Masks a body that was cut in the middle.
	 */
	@Test
	void masksTruncatedBodies() {
		assertThat(mask("{\"a\":1,\"password\":\"abc", "password")).isEqualTo("{\"a\":1,\"password\":\"********\"");
		assertThat(mask("{\"password\":{\"x\":[1,2", "password")).isEqualTo("{\"password\":\"********\"");
		assertThat(mask("{\"password\":", "password")).isEqualTo("{\"password\":");
		assertThat(mask("{\"password", "password")).isEqualTo("{\"password");
	}

	/**
	 * Returns the input as it is when there is nothing to mask.
	 */
	@Test
	void returnsInputWhenThereIsNothingToMask() {
		assertThat(mask(null, "a")).isNull();
		assertThat(mask("", "a")).isEmpty();
		assertThat(mask("{\"a\":\"b\"}")).isEqualTo("{\"a\":\"b\"}");
		assertThat(masker.hideFields("{\"a\":\"b\"}", null)).isEqualTo("{\"a\":\"b\"}");
		assertThat(mask("not json at all", "a")).isEqualTo("not json at all");
		assertThat(mask("{\"a\":\"b\"}", (String) null)).isEqualTo("{\"a\":\"b\"}");
	}
}
