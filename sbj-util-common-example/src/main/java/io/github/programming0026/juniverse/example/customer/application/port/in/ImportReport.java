package io.github.programming0026.juniverse.example.customer.application.port.in;

import io.github.programming0026.juniverse.example.customer.domain.Customer;

import java.util.List;

/**
 * What an import did: the customers that were stored and the lines that were not. A bad line does not stop
 * the others.
 *
 * @param created the customers that were stored, in the order of their lines
 * @param rejected the lines that were not stored, in order
 * @author Java Universe
 */
public record ImportReport(List<Customer> created, List<RejectedLine> rejected) {
}
