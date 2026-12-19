package io.github.programming0026.juniverse.example.customer.application.port.in;

import io.github.programming0026.juniverse.example.customer.domain.Customer;

import java.util.List;

/**
 * Input port: what the application can do with customers. The web layer calls it, and does not know who
 * implements it. A missing customer is a {@code CustomerNotFoundException} and a repeated email an
 * {@code EmailAlreadyUsedException}.
 */
public interface CustomerUseCases {

    /**
     * Creates a customer.
     *
     * @param command the data of the new customer
     * @return the stored customer, with its id
     * @throws io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException
     *         if the email is used by another customer
     */
    Customer create(CustomerCommand command);

    /**
     * Lists all the customers.
     *
     * @return the customers, empty if there is none
     */
    List<Customer> findAll();

    /**
     * Gets a customer.
     *
     * @param id the id of the customer
     * @return the customer
     * @throws io.github.programming0026.juniverse.example.customer.domain.CustomerNotFoundException
     *         if there is no customer with that id
     */
    Customer findById(Long id);

    /**
     * Replaces the data of a customer.
     *
     * @param id the id of the customer
     * @param command the new data
     * @return the stored customer
     * @throws io.github.programming0026.juniverse.example.customer.domain.CustomerNotFoundException
     *         if there is no customer with that id
     * @throws io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException
     *         if the email is used by another customer
     */
    Customer update(Long id, CustomerCommand command);

    /**
     * Deletes a customer.
     *
     * @param id the id of the customer
     * @throws io.github.programming0026.juniverse.example.customer.domain.CustomerNotFoundException
     *         if there is no customer with that id
     */
    void delete(Long id);
}
