package io.github.programming0026.juniverse.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * A validation error of one field.
 *
 * @param field the field
 * @param message the message
 * @param rejectedValue the rejected value
 * @author Java Universe
 */
public record ValidationError(String field, String message,
		@JsonInclude(JsonInclude.Include.NON_NULL) Object rejectedValue) {
}
