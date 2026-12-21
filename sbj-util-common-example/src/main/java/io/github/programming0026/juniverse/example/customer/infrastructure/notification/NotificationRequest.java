package io.github.programming0026.juniverse.example.customer.infrastructure.notification;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * The body of the notice that a customer was created. An invalid value is answered by the library with a 400
 * that lists each field.
 *
 * @param customerId the id of the new customer, a positive number
 * @param email the email of the new customer, which must be a well-formed email address
 * @author Java Universe
 */
public record NotificationRequest(
        @NotNull @Positive Long customerId,
        @NotBlank @Email String email) {
}
