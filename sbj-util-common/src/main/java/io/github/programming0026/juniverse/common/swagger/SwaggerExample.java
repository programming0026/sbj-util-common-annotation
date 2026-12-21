package io.github.programming0026.juniverse.common.swagger;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * An example of a request or a response, as it is written in the examples file of a tag.
 *
 * @param statusCode HTTP status code of the example, only used by responses
 * @param description short description of the example, it is also its name in the documentation
 * @param example the example payload
 * @param schema optional name of a schema of the OpenAPI components to document the payload with
 * @author Java Universe
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SwaggerExample(Integer statusCode, String description, Object example, String schema) {
}
