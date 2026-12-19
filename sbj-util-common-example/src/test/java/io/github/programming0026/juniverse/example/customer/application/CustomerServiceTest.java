package io.github.programming0026.juniverse.example.customer.application;

import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;
import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerRepository;
import io.github.programming0026.juniverse.example.customer.domain.Customer;
import io.github.programming0026.juniverse.example.customer.domain.CustomerNotFoundException;
import io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests the use cases with plain objects: no Spring, no database. The repository is a fake in memory.
 */
class CustomerServiceTest {

    /** Fixed clock, so the creation date is always the same. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC);

    /** Fake repository that keeps the customers in memory. */
    private final InMemoryCustomerRepository repository = new InMemoryCustomerRepository();
    /** The use cases under test. */
    private final CustomerService service = new CustomerService(repository, CLOCK);

    /**
     * Builds the data of a customer with the given name and email.
     */
    private static CustomerCommand command(String name, String email) {
        return new CustomerCommand(name, email, "TOAA800101ABC");
    }

    /**
     * Stores the new customer with an id and the time of the clock.
     */
    @Test
    void createStoresTheCustomerWithTheTimeOfTheClock() {
        Customer created = service.create(command("Ana", "ana@example.com"));

        assertThat(created.id()).isNotNull();
        assertThat(created.createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 18, 10, 0));
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    /**
     * Rejects an email that is already used, whatever its case.
     */
    @Test
    void createRejectsARepeatedEmail() {
        service.create(command("Ana", "ana@example.com"));

        assertThatThrownBy(() -> service.create(command("Other", "ANA@example.com")))
                .isInstanceOf(EmailAlreadyUsedException.class);
    }

    /**
     * Replaces the data of the customer and keeps its id and creation date.
     */
    @Test
    void updateReplacesTheDataAndKeepsIdAndCreationDate() {
        Customer created = service.create(command("Ana", "ana@example.com"));

        Customer updated = service.update(created.id(), command("Ana Ruiz", "ana@example.com"));

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.createdAt()).isEqualTo(created.createdAt());
        assertThat(updated.name()).isEqualTo("Ana Ruiz");
    }

    /**
     * Rejects the email of another customer, but accepts the one that the customer already has.
     */
    @Test
    void updateRejectsTheEmailOfAnotherCustomerButNotTheOwn() {
        service.create(command("Ana", "ana@example.com"));
        Customer luis = service.create(command("Luis", "luis@example.com"));

        assertThat(service.update(luis.id(), command("Luis P", "luis@example.com")).name()).isEqualTo("Luis P");
        assertThatThrownBy(() -> service.update(luis.id(), command("Luis", "ana@example.com")))
                .isInstanceOf(EmailAlreadyUsedException.class);
    }

    /**
     * Fails with not found when the customer does not exist, in every use case that needs one.
     */
    @Test
    void aMissingCustomerIsNotFound() {
        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(CustomerNotFoundException.class).hasMessage("Customer 99 not found");
        assertThatThrownBy(() -> service.update(99L, command("A", "a@example.com")))
                .isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(CustomerNotFoundException.class);
    }

    /**
     * Removes the customer from the repository.
     */
    @Test
    void deleteRemovesTheCustomer() {
        Customer created = service.create(command("Ana", "ana@example.com"));

        service.delete(created.id());

        assertThat(service.findAll()).isEmpty();
    }

    /** A repository that keeps the customers in a list. */
    private static final class InMemoryCustomerRepository implements CustomerRepository {

        /** The stored customers. */
        private final List<Customer> customers = new ArrayList<>();
        /** The last id that was given. */
        private long lastId;

        /**
         * Stores the customer, and gives it the next id when it has none.
         */
        @Override
        public Customer save(Customer customer) {
            Customer stored = customer.id() == null
                    ? new Customer(++lastId, customer.name(), customer.email(), customer.taxId(),
                            customer.createdAt())
                    : customer;
            customers.removeIf(existing -> existing.id().equals(stored.id()));
            customers.add(stored);
            return stored;
        }

        /**
         * Finds a customer by its id.
         */
        @Override
        public Optional<Customer> findById(Long id) {
            return customers.stream().filter(customer -> customer.id().equals(id)).findFirst();
        }

        /**
         * Gives a copy of every stored customer.
         */
        @Override
        public List<Customer> findAll() {
            return List.copyOf(customers);
        }

        /**
         * Removes the customer with the given id.
         */
        @Override
        public void deleteById(Long id) {
            customers.removeIf(customer -> customer.id().equals(id));
        }

        /**
         * Tells if a customer has the email, whatever its case.
         */
        @Override
        public boolean existsByEmail(String email) {
            return customers.stream().anyMatch(customer -> customer.email().equalsIgnoreCase(email));
        }

        /**
         * Tells if a customer other than the one with the id has the email.
         */
        @Override
        public boolean existsByEmailAndIdNot(String email, Long id) {
            return customers.stream()
                    .anyMatch(customer -> customer.email().equalsIgnoreCase(email) && !customer.id().equals(id));
        }
    }
}
