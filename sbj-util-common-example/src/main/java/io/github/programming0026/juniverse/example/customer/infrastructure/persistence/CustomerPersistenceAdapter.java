package io.github.programming0026.juniverse.example.customer.infrastructure.persistence;

import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerRepository;
import io.github.programming0026.juniverse.example.customer.domain.Customer;
import io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Implements the output port with Spring Data JPA. It converts between the domain customer and the JPA entity,
 * and turns the unique constraint of the email into a domain exception.
 *
 * @author Java Universe
 */
@Component
public class CustomerPersistenceAdapter implements CustomerRepository {

    private final CustomerJpaRepository jpa;

    /**
     * Creates the adapter.
     *
     * @param jpa the Spring Data repository
     */
    public CustomerPersistenceAdapter(CustomerJpaRepository jpa) {
        this.jpa = jpa;
    }

    /**
     * Stores the customer and flushes at once, so a repeated email fails here and not later at commit time.
     *
     * @param customer the customer to store
     * @return the stored customer, with its id
     * @throws EmailAlreadyUsedException if the unique constraint of the email is violated
     */
    @Override
    @Transactional
    public Customer save(Customer customer) {
        try {
            return toDomain(jpa.saveAndFlush(toEntity(customer)));
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyUsedException();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Customer> findById(Long id) {
        return jpa.findById(id).map(CustomerPersistenceAdapter::toDomain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public List<Customer> findAll() {
        return jpa.findAll().stream().map(CustomerPersistenceAdapter::toDomain).toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void deleteById(Long id) {
        jpa.deleteById(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return jpa.existsByEmailIgnoreCase(email);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmailAndIdNot(String email, Long id) {
        return jpa.existsByEmailIgnoreCaseAndIdNot(email, id);
    }

    /**
     * Converts the JPA entity into the domain customer.
     *
     * @param entity the entity
     * @return the customer
     */
    private static Customer toDomain(CustomerEntity entity) {
        return new Customer(entity.getId(), entity.getName(), entity.getEmail(), entity.getTaxId(),
                entity.getCreatedAt());
    }

    /**
     * Converts the domain customer into the JPA entity.
     *
     * @param customer the customer
     * @return the entity
     */
    private static CustomerEntity toEntity(Customer customer) {
        return new CustomerEntity(customer.id(), customer.name(), customer.email(), customer.taxId(),
                customer.createdAt());
    }
}
