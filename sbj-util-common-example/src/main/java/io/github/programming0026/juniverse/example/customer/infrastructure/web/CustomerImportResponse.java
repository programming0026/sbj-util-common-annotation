package io.github.programming0026.juniverse.example.customer.infrastructure.web;

import io.github.programming0026.juniverse.example.customer.application.port.in.RejectedLine;

import java.util.List;

/**
 * What an import did, as the API answers it.
 *
 * @param created the customers that were stored
 * @param rejected the lines that were not stored, each with its reason
 * @author Java Universe
 */
public record CustomerImportResponse(List<CustomerResponse> created, List<RejectedLine> rejected) {
}
