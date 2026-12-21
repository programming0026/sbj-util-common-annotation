package io.github.programming0026.juniverse.example.customer.application;

import io.github.programming0026.juniverse.common.pattern.Result;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerUseCases;
import io.github.programming0026.juniverse.example.customer.application.port.in.ImportReport;
import io.github.programming0026.juniverse.example.customer.application.port.in.RejectedLine;
import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerNotifier;
import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerRepository;
import io.github.programming0026.juniverse.example.customer.domain.Customer;
import io.github.programming0026.juniverse.example.customer.domain.CustomerNotFoundException;
import io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The use cases of the customers. It only depends on the domain and on its own ports, with no Spring and no
 * library annotation, so it can be tested with plain objects. {@code CustomerConfig} registers it as a bean.
 *
 * @author Java Universe
 */
public class CustomerService implements CustomerUseCases {

    private final CustomerRepository repository;
    private final Clock clock;
    private final CustomerNotifier notifier;

    /**
     * Creates the use cases.
     *
     * @param repository the output port used to store the customers
     * @param clock the clock that gives the creation date
     * @param notifier the output port that tells that a customer was created
     */
    public CustomerService(CustomerRepository repository, Clock clock, CustomerNotifier notifier) {
        this.repository = repository;
        this.clock = clock;
        this.notifier = notifier;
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
        Customer created = repository.save(Customer.create(
                command.name(), command.email(), command.taxId(), LocalDateTime.now(clock)));
        notifier.customerCreated(created);
        return created;
    }

    /**
     * Creates the customers of a list of lines. Each line goes through its own {@link Result}, so the first
     * rule that it breaks, or the error of storing it, is kept as text and the next lines go on.
     *
     * @param lines the lines to import
     * @return the customers that were stored and the lines that were not
     */
    @Override
    public ImportReport importFrom(List<String> lines) {
        List<Customer> created = new ArrayList<>();
        List<RejectedLine> rejected = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            int number = index + 1;
            CustomerLineParser.parse(line)
                    .flatMap(this::createOrExplain)
                    .peek(created::add)
                    .peekError(reason -> rejected.add(new RejectedLine(number, line, reason)));
        }
        return new ImportReport(List.copyOf(created), List.copyOf(rejected));
    }

    /**
     * Creates a customer and gives the reason as text when it cannot be done, for instance a repeated email.
     *
     * @param command the data of the customer
     * @return the stored customer, or why it was not stored
     */
    private Result<Customer, String> createOrExplain(CustomerCommand command) {
        return Result.of(() -> create(command))
                .mapError(error -> error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName());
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
