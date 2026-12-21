package io.github.programming0026.juniverse.example.customer.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Switches on {@code @Async} and {@code @Scheduled}. The library needs nothing else for them: Spring Boot gives
 * both their executors, and {@code @EnableTrace} adds to them the decorator that carries the trace id.
 *
 * @author Java Universe
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncAndSchedulingConfig {
}
