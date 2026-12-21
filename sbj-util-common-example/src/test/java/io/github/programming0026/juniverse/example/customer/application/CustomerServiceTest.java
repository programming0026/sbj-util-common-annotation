package io.github.programming0026.juniverse.example.customer.application;

import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;
import io.github.programming0026.juniverse.example.customer.application.port.in.ImportReport;
import io.github.programming0026.juniverse.example.customer.application.port.in.RejectedLine;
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
 *
 * @author Java Universe
 */
class CustomerServiceTest {

    /** Fixed clock, so the creation date is always the same. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC);

    /** Fake repository that keeps the customers in memory. */
    private final InMemoryCustomerRepository repository = new InMemoryCustomerRepository();
    /** Fake notifier that remembers the customers it was told about. */
    private final List<Customer> notified = new ArrayList<>();
    /** The use cases under test. */
    private final CustomerService service = new CustomerService(repository, CLOCK, notified::add);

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
     * Tells the notifier about the customer that was stored, with its id, and about no other.
     */
    @Test
    void createTellsTheNotifierAboutTheStoredCustomer() {
        Customer created = service.create(command("Ana", "ana@example.com"));

        assertThat(notified).containsExactly(created);
        assertThat(notified.getFirst().id()).isNotNull();
    }

    /**
     * Does not tell the notifier about a customer that was rejected.
     */
    @Test
    void aRejectedCreationIsNotNotified() {
        service.create(command("Ana", "ana@example.com"));
        notified.clear();

        assertThatThrownBy(() -> service.create(command("Other", "ana@example.com")))
                .isInstanceOf(EmailAlreadyUsedException.class);

        assertThat(notified).isEmpty();
    }

    /**
     * Imports the good lines and reports the others with their position and reason, without stopping.
     */
    @Test
    void importStoresTheGoodLinesAndReportsTheOthers() {
        ImportReport report = service.importFrom(java.util.Arrays.asList(
                "Ana Torres,ana@example.com,TOAA800101ABC",
                "",
                "Luis,luis@example.com",
                "Eva,not-an-email,TOAA800101ABC",
                "Eva,eva@example.com,short",
                "Ana Again,ANA@example.com,TOAA800101ABC",
                null,
                "Pedro Ruiz , pedro@example.com , RUPE800101XYZ"));

        assertThat(report.created()).extracting(Customer::email).containsExactly("ana@example.com", "pedro@example.com");
        assertThat(report.created()).extracting(Customer::name).containsExactly("Ana Torres", "Pedro Ruiz");
        assertThat(report.rejected()).extracting(RejectedLine::number).containsExactly(2, 3, 4, 5, 6, 7);
        assertThat(report.rejected()).extracting(RejectedLine::reason).containsExactly(
                "The line is empty",
                "Expected 3 fields (name,email,taxId) but found 2",
                "The email is not valid: not-an-email",
                "The tax id must have 8 to 13 uppercase letters or digits",
                "A customer with that email already exists",
                "The line is empty");
        assertThat(notified).hasSize(2);
    }

    /**
     * Reports nothing for an empty list.
     */
    @Test
    void importOfNothingIsAnEmptyReport() {
        ImportReport report = service.importFrom(List.of());

        assertThat(report.created()).isEmpty();
        assertThat(report.rejected()).isEmpty();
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
