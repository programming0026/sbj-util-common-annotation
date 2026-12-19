package io.github.programming0026.juniverse.example.customer.application;

import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerUseCases;
import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerRepository;
import io.github.programming0026.juniverse.example.customer.domain.Customer;
import io.github.programming0026.juniverse.example.customer.domain.CustomerNotFoundException;
import io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The use cases of the customers. It only depends on the domain and on its own ports, with no Spring and no
 * library annotation, so it can be tested with plain objects. {@code CustomerConfig} registers it as a bean.
 */
public class CustomerService implements CustomerUseCases {

    private final CustomerRepository repository;
    private final Clock clock;

    /**
     * Creates the use cases.
     *
     * @param repository the output port used to store the customers
     * @param clock the clock that gives the creation date
     */
    public CustomerService(CustomerRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Creates a customer, unless another one already has the email (compared ignoring case).
     *
     * @param command the data of the new customer
     * @return the stored customer, with its id
     * @throws EmailAlreadyUsedException if the email is used by another customer
     */
    @Override
    public Customer create(CustomerCommand command) {
        if (repository.existsByEmail(command.email())) {
            throw new EmailAlreadyUsedException();
        }
        return repository.save(Customer.create(
                command.name(), command.email(), command.taxId(), LocalDateTime.now(clock)));
    }

    /**
     * Lists all the customers.
     *
     * @return the customers, empty if there is none
     */
    @Override
    public List<Customer> findAll() {
        return repository.findAll();
    }

    /**
     * Gets a customer.
     *
     * @param id the id of the customer
     * @return the customer
     * @throws CustomerNotFoundException if there is no customer with that id
     */
    @Override
    public Customer findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    /**
     * Replaces the data of a customer. The customer keeps its id and creation date, and may keep its own email.
     *
     * @param id the id of the customer
     * @param command the new data
     * @return the stored customer
     * @throws CustomerNotFoundException if there is no customer with that id
     * @throws EmailAlreadyUsedException if the email is used by another customer
     */
    @Override
    public Customer update(Long id, CustomerCommand command) {
        Customer customer = findById(id);
        if (repository.existsByEmailAndIdNot(command.email(), id)) {
            throw new EmailAlreadyUsedException();
        }
        return repository.save(customer.withDetails(command.name(), command.email(), command.taxId()));
    }

    /**
     * Deletes a customer.
     *
     * @param id the id of the customer
     * @throws CustomerNotFoundException if there is no customer with that id
     */
    @Override
    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }
}
