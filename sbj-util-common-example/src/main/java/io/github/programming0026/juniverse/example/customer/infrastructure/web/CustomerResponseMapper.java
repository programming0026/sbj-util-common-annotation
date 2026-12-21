package io.github.programming0026.juniverse.example.customer.infrastructure.web;

import io.github.programming0026.juniverse.common.pattern.Transformer;
import io.github.programming0026.juniverse.example.customer.domain.Customer;
import org.springframework.stereotype.Component;

/**
 * Converts a domain customer into the response of the API, with the {@link Transformer} of the library. Its
 * default method converts a whole list.
 *
 * @author Java Universe
 */
@Component
public class CustomerResponseMapper implements Transformer<CustomerResponse, Customer> {

    /**
     * Converts a customer into its response.
     *
     * @param customer the domain customer
     * @return the response
     */
    @Override
    public CustomerResponse transform(Customer customer) {
        return new CustomerResponse(customer.id(), customer.name(), customer.email(), customer.taxId(),
                customer.createdAt());
    }
}
