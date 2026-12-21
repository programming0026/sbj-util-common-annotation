package io.github.programming0026.juniverse.example.customer.infrastructure.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * The lines of an import, {@code name,email,taxId} each. A bad line is reported in the answer and does not
 * make the request fail, so the lines are not validated here.
 *
 * @param lines the lines, between 1 and 500
 * @author Java Universe
 */
public record CustomerImportRequest(@NotNull @Size(min = 1, max = 500) List<String> lines) {
}
