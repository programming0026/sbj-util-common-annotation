package io.github.programming0026.juniverse.example.customer.application.port.in;

/**
 * The data needed to create or replace a customer.
 *
 * @param name the name
 * @param email the email
 * @param taxId the tax id
 * @author Java Universe
 */
public record CustomerCommand(String name, String email, String taxId) {
}
