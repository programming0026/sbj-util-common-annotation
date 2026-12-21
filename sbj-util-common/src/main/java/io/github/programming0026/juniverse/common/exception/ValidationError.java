package io.github.programming0026.juniverse.common.exception;

/**
 * A validation error of one field.
 *
 * @param field the field
 * @param message the message
 * @param rejectedValue the rejected value
 * @author Java Universe
 */
public record ValidationError(String field, String message, Object rejectedValue) {
}
