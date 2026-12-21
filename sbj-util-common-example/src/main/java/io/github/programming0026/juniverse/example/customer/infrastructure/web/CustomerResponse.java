package io.github.programming0026.juniverse.example.customer.infrastructure.web;

import java.time.LocalDateTime;

/**
 * A customer as the API returns it.
 *
 * @param id the id
 * @param name the name
 * @param email the email
 * @param taxId the tax id, it is masked in the request and response logs
 * @param createdAt the creation date
 * @author Java Universe
 */
public record CustomerResponse(Long id, String name, String email, String taxId, LocalDateTime createdAt) {
}
