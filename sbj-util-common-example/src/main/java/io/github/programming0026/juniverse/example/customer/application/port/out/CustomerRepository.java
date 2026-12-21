package io.github.programming0026.juniverse.example.customer.application.port.out;

import io.github.programming0026.juniverse.example.customer.domain.Customer;

import java.util.List;
import java.util.Optional;

/**
 * Output port: what the application needs to store customers. The infrastructure implements it, so the
 * application does not depend on JPA or on any database. {@link #save(Customer)} throws an
 * {@code EmailAlreadyUsedException} if another customer has the email.
 *
 * @author Java Universe
 */
public interface CustomerRepository {

    /**
     * Stores a customer, new or changed.
     *
     * @param customer the customer to store
     * @return the stored customer, with its id
     * @throws io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException
     *         if another customer has the email
     */
    Customer save(Customer customer);

    /**
     * Looks for a customer.
     *
     * @param id the id of the customer
     * @return the customer, or empty if there is none with that id
     */
    Optional<Customer> findById(Long id);

    /**
     * Lists all the stored customers.
     *
     * @return the customers, empty if there is none
     */
    List<Customer> findAll();

    /**
     * Deletes a customer. Nothing happens if it does not exist.
     *
     * @param id the id of the customer
     */
    void deleteById(Long id);

    /**
     * Tells if a customer has the email, ignoring case.
     *
     * @param email the email
     * @return true if a customer has it
     */
    boolean existsByEmail(String email);

    /**
     * Tells if a customer other than the given one has the email, ignoring case.
     *
     * @param email the email
     * @param id the id of the customer to leave out
     * @return true if another customer has it
     */
    boolean existsByEmailAndIdNot(String email, Long id);
}
