package io.github.programming0026.juniverse.common.swagger;

import java.util.List;

/**
 * The content of an examples file.
 *
 * @param operations operations that define examples
 * @author Java Universe
 */
public record SwaggerExamples(List<SwaggerOperation> operations) {
}
