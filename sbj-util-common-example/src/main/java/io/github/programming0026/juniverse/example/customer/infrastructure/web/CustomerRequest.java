package io.github.programming0026.juniverse.example.customer.infrastructure.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Data to create or replace a customer, as it comes in the HTTP body. The validation lives here, in the web
 * layer; an invalid value is answered by the library with a 400 and the list of {@code errors}.
 *
 * @param name the name
 * @param email the email, unique
 * @param taxId the tax id, between 8 and 13 uppercase letters or digits
 * @author Java Universe
 */
public record CustomerRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "[A-Z0-9]{8,13}", message = "must have 8 to 13 uppercase letters or digits")
        String taxId) {
}
