package io.github.programming0026.juniverse.example.customer.infrastructure.config;

import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerUseCases;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Creates two customers when the application starts, so the API has data to show. The tests do not use it
 * ({@code @Profile("!test")}).
 *
 * @author Java Universe
 */
@Component
@Profile("!test")
public class CustomerDataLoader implements CommandLineRunner {

    private final CustomerUseCases useCases;

    /**
     * Creates the loader.
     *
     * @param useCases the use cases used to create the customers
     */
    public CustomerDataLoader(CustomerUseCases useCases) {
        this.useCases = useCases;
    }

    /**
     * Creates the two example customers.
     *
     * @param args the command line arguments, not used
     */
    @Override
    public void run(String... args) {
        useCases.create(new CustomerCommand("Ana Torres", "ana@example.com", "TOAA800101ABC"));
        useCases.create(new CustomerCommand("Luis Pérez", "luis@example.com", "PELL750505XYZ"));
    }
}
