package io.github.programming0026.juniverse.example.customer.domain;

/**
 * Another customer already has that email. It says nothing about HTTP: the web layer decides that it is a 409.
 *
 * @author Java Universe
 */
public class EmailAlreadyUsedException extends RuntimeException {

    /**
     * Creates the exception.
     */
    public EmailAlreadyUsedException() {
        super("A customer with that email already exists");
    }
}
