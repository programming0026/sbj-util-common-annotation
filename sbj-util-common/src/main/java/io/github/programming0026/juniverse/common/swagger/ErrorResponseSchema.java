package io.github.programming0026.juniverse.common.swagger;

import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;

import java.util.List;

/**
 * The OpenAPI schema of the error body written by the global exception handler of the library.
 *
 * @author Java Universe
 */
public final class ErrorResponseSchema {

	/** The name of the schema in the components of the OpenAPI document. */
	public static final String NAME = "ServiceErrorResponse";

	/** The name of the property that holds the message, in the error and in each validation error. */
	private static final String MESSAGE = "message";

	/**
	 * Private constructor to prevent instantiation.
	 */
	private ErrorResponseSchema() {
	}

	/**
	 * Creates the schema of the error body, without the rejected value of the validation errors.
	 *
	 * @param timestampWithOffset true if the timestamp is written with the offset of the time zone
	 * @return the schema
	 */
	public static ObjectSchema create(boolean timestampWithOffset) {
		return create(timestampWithOffset, false);
	}

	/**
	 * Creates the schema of the error body.
	 *
	 * @param timestampWithOffset true if the timestamp is written with the offset of the time zone
	 * @param includeRejectedValue true if the validation errors include the rejected value
	 * @return the schema
	 */
	public static ObjectSchema create(boolean timestampWithOffset, boolean includeRejectedValue) {
		StringSchema timestamp = new StringSchema();
		timestamp.setDescription("Date and time of the error");
		if (timestampWithOffset) {
			timestamp.setFormat("date-time");
			timestamp.setExample("2026-12-18T10:15:30.123-06:00");
		} else {
			timestamp.setExample("2026-12-18T10:15:30.123");
		}

		ObjectSchema validationError = new ObjectSchema();
		validationError.addProperty("field", new StringSchema());
		validationError.addProperty(MESSAGE, new StringSchema());
		if (includeRejectedValue) {
			validationError.addProperty("rejectedValue",
					new Schema<>().description("The value that was rejected, of any type"));
		}

		ObjectSchema schema = new ObjectSchema();
		schema.setDescription("Error returned by the service");
		schema.addProperty("status", new IntegerSchema().format("int32").example(400));
		schema.addProperty("title", new StringSchema().example("Bad Request"));
		schema.addProperty("timestamp", timestamp);
		schema.addProperty("error", new StringSchema().example("Bad Request"));
		schema.addProperty(MESSAGE, new StringSchema().example("The data provided is invalid."));
		schema.addProperty("path", new StringSchema().example("/api/users"));
		schema.addProperty("trace", new StringSchema().example("3d8cba78-ab24-4371-b431-1549dceba3cc"));
		schema.addProperty("errors", new ArraySchema().items(validationError)
				.description("Validation errors, only present when the request data is invalid"));
		schema.setRequired(List.of("status", "timestamp", "error", MESSAGE, "path", "trace"));
		return schema;
	}
}
