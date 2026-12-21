package io.github.programming0026.juniverse.common.reqres;

import io.github.programming0026.juniverse.common.util.Constants;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Masks the value of sensitive fields in a JSON text.
 * The text is scanned token by token instead of being parsed, so the original formatting is kept
 * and truncated or malformed bodies are still masked. Keys are matched ignoring case, at any depth.
 * Strings (including escaped quotes), booleans, objects and arrays are replaced by a mask string,
 * numbers by a numeric mask, and {@code null} is left as it is.
 *
 * @author Java Universe
 */
public class JsonDataMasker {

	/** Characters that end a value that is not a string, an object or an array. */
	private static final String VALUE_END = ",}] \t\r\n";

	/** A JSON number. */
	private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?");

	/**
	 * Hide fields.
	 *
	 * @param json the json text
	 * @param fields the names of the fields to hide
	 * @return the text with the values of those fields masked
	 */
	public String hideFields(String json, String[] fields) {
		if (json == null || json.isEmpty() || fields == null || fields.length == 0) {
			return json;
		}
		Set<String> hidden = Arrays.stream(fields)
				.filter(Objects::nonNull)
				.map(field -> field.toLowerCase(Locale.ROOT))
				.collect(Collectors.toSet());

		int length = json.length();
		StringBuilder out = new StringBuilder(length);
		int i = 0;
		while (i < length) {
			if (json.charAt(i) != '"') {
				out.append(json.charAt(i));
				i++;
				continue;
			}
			int end = endOfString(json, i);
			out.append(json, i, end);
			int colon = skipWhitespace(json, end);
			if (colon < length && json.charAt(colon) == ':' && isHidden(json, i, end, hidden)) {
				int valueStart = skipWhitespace(json, colon + 1);
				out.append(json, end, valueStart);
				i = maskValue(json, valueStart, out);
			} else {
				i = end;
			}
		}
		return out.toString();
	}

	/**
	 * Checks whether the key delimited by the quotes at start and end is one of the hidden fields.
	 *
	 * @param json the text
	 * @param start the index of the opening quote
	 * @param end the index after the closing quote
	 * @param hidden the hidden field names, in lower case
	 * @return true, if the key must be hidden
	 */
	private boolean isHidden(String json, int start, int end, Set<String> hidden) {
		if (end - start < 2 || json.charAt(end - 1) != '"') {
			return false;
		}
		return hidden.contains(json.substring(start + 1, end - 1).toLowerCase(Locale.ROOT));
	}

	/**
	 * Writes the masked version of the value that starts at the given index.
	 *
	 * @param json the text
	 * @param start the index where the value starts
	 * @param out the output
	 * @return the index after the value
	 */
	private int maskValue(String json, int start, StringBuilder out) {
		int length = json.length();
		if (start >= length) {
			return length;
		}
		char first = json.charAt(start);
		if (first == '"') {
			appendMaskedString(out);
			return endOfString(json, start);
		}
		if (first == '{' || first == '[') {
			appendMaskedString(out);
			return endOfStructure(json, start);
		}
		int end = start;
		while (end < length && VALUE_END.indexOf(json.charAt(end)) < 0) {
			end++;
		}
		String token = json.substring(start, end);
		if ("null".equals(token)) {
			out.append(token);
		} else if (NUMBER.matcher(token).matches()) {
			out.append(Constants.MASK_NUMERIC);
		} else {
			appendMaskedString(out);
		}
		return end;
	}

	/**
	 * Appends the mask as a JSON string.
	 *
	 * @param out the output
	 */
	private void appendMaskedString(StringBuilder out) {
		out.append('"').append(Constants.MASK_VALUE).append('"');
	}

	/**
	 * Finds the end of the string that starts at the given quote.
	 *
	 * @param json the text
	 * @param start the index of the opening quote
	 * @return the index after the closing quote, or the length of the text if it is not closed
	 */
	private int endOfString(String json, int start) {
		int length = json.length();
		int i = start + 1;
		while (i < length) {
			char c = json.charAt(i);
			if (c == '"') {
				return i + 1;
			}
			i += c == '\\' ? 2 : 1;
		}
		return length;
	}

	/**
	 * Finds the end of the object or array that starts at the given index.
	 *
	 * @param json the text
	 * @param start the index of the opening brace or bracket
	 * @return the index after the matching closing character, or the length of the text if it is not closed
	 */
	private int endOfStructure(String json, int start) {
		int length = json.length();
		int depth = 0;
		int i = start;
		while (i < length) {
			char c = json.charAt(i);
			if (c == '"') {
				i = endOfString(json, i);
				continue;
			}
			if (c == '{' || c == '[') {
				depth++;
			} else if (c == '}' || c == ']') {
				depth--;
				if (depth == 0) {
					return i + 1;
				}
			}
			i++;
		}
		return length;
	}

	/**
	 * Skips the white space starting at the given index.
	 *
	 * @param json the text
	 * @param from the index where to start
	 * @return the index of the first character that is not white space
	 */
	private int skipWhitespace(String json, int from) {
		int i = from;
		while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
			i++;
		}
		return i;
	}
}
