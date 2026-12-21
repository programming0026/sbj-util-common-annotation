package io.github.programming0026.juniverse.example.customer.domain;

import java.time.LocalDateTime;

/**
 * A customer. It is plain Java: it knows nothing about the database, the web or any framework, and it is
 * immutable, so a change always gives a new customer.
 *
 * @param id the id, null until the customer is stored
 * @param name the name
 * @param email the email, unique
 * @param taxId the tax id
 * @param createdAt when the customer was created
 * @author Java Universe
 */
public record Customer(Long id, String name, String email, String taxId, LocalDateTime createdAt) {

    /**
     * Creates a customer that is not stored yet.
     *
     * @param name the name
     * @param email the email
     * @param taxId the tax id
     * @param now the creation date
     * @return the new customer, without id
     */
    public static Customer create(String name, String email, String taxId, LocalDateTime now) {
        return new Customer(null, name, email, taxId, now);
    }

    /**
     * Replaces the data of the customer, keeping its id and creation date.
     *
     * @param newName the new name
     * @param newEmail the new email
     * @param newTaxId the new tax id
     * @return the changed customer
     */
    public Customer withDetails(String newName, String newEmail, String newTaxId) {
        return new Customer(id, newName, newEmail, newTaxId, createdAt);
    }
}
