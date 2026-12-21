package io.github.programming0026.juniverse.example.customer.application.port.out;

import io.github.programming0026.juniverse.example.customer.domain.Customer;

/**
 * Output port: how the application tells other systems that something happened to a customer. The
 * infrastructure decides how (here, a call to another service), and the application does not wait for it.
 *
 * @author Java Universe
 */
public interface CustomerNotifier {

    /**
     * Tells that a customer was created. It must not fail: a notice that cannot be sent is the problem of the
     * implementation, and it must not undo the creation.
     *
     * @param customer the new customer, with its id
     */
    void customerCreated(Customer customer);
}
