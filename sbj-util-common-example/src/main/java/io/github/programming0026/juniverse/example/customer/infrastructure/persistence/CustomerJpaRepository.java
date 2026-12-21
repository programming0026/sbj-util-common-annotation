package io.github.programming0026.juniverse.example.customer.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data repository. Only the persistence adapter uses it.
 *
 * @author Java Universe
 */
public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, Long> {

    /**
     * Tells if a customer has the email, ignoring case.
     *
     * @param email the email
     * @return true if a customer has it
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Tells if a customer other than the given one has the email, ignoring case.
     *
     * @param email the email
     * @param id the id of the customer to leave out
     * @return true if another customer has it
     */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
