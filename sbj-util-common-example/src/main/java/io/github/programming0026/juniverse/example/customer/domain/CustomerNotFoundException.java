package io.github.programming0026.juniverse.example.customer.domain;

/**
 * There is no customer with the given id. It says nothing about HTTP: the web layer decides that it is a 404.
 *
 * @author Java Universe
 */
public class CustomerNotFoundException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param id the id that was not found
     */
    public CustomerNotFoundException(Long id) {
        super("Customer " + id + " not found");
    }
}
