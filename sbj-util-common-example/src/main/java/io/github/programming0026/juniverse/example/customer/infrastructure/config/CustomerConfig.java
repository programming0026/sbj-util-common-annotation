package io.github.programming0026.juniverse.example.customer.infrastructure.config;

import io.github.programming0026.juniverse.example.customer.application.CustomerService;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerUseCases;
import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerNotifier;
import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Wires the application: the use cases do not use Spring, so they are created here, with the output port that
 * the infrastructure provides.
 *
 * @author Java Universe
 */
@Configuration
public class CustomerConfig {

    /**
     * The clock that gives the creation date of the customers, in the time zone of the application.
     *
     * @param timeZone the zone id from the {@code app.time-zone} property
     * @return the clock
     */
    @Bean
    public Clock clock(@Value("${app.time-zone}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }

    /**
     * The use cases of the customers. The class has no Spring annotations, so it is created here.
     *
     * @param repository the output port, implemented by the persistence adapter
     * @param clock the clock
     * @param notifier the output port that tells that a customer was created
     * @return the use cases
     */
    @Bean
    public CustomerUseCases customerUseCases(CustomerRepository repository, Clock clock, CustomerNotifier notifier) {
        return new CustomerService(repository, clock, notifier);
    }
}
