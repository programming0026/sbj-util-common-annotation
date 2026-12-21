package io.github.programming0026.juniverse.example.customer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * The customer as JPA stores it. It stays inside the persistence package: the rest of the application only
 * sees the domain {@code Customer}.
 *
 * @author Java Universe
 */
@Entity
@Table(name = "customers")
public class CustomerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 13)
    private String taxId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Constructor required by JPA.
     */
    protected CustomerEntity() {
    }

    /**
     * Creates an entity with all its data.
     *
     * @param id the id, null for a new customer
     * @param name the name
     * @param email the email
     * @param taxId the tax id
     * @param createdAt the creation date
     */
    public CustomerEntity(Long id, String name, String email, String taxId, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.taxId = taxId;
        this.createdAt = createdAt;
    }

    /**
     * @return the id, null until the customer is stored
     */
    public Long getId() {
        return id;
    }

    /**
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * @return the email
     */
    public String getEmail() {
        return email;
    }

    /**
     * @return the tax id
     */
    public String getTaxId() {
        return taxId;
    }

    /**
     * @return the creation date
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
