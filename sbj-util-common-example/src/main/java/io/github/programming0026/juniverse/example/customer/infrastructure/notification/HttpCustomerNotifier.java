package io.github.programming0026.juniverse.example.customer.infrastructure.notification;

import io.github.programming0026.juniverse.common.pattern.Try;
import io.github.programming0026.juniverse.example.customer.application.port.out.CustomerNotifier;
import io.github.programming0026.juniverse.example.customer.domain.Customer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Tells another service that a customer was created, with an HTTP call. It shows three things of the library
 * together:
 * <ul>
 *   <li>{@code @Async}: the call runs in another thread, and the trace id of the request is still in its logs,
 *       because {@code @EnableTrace} carries it to the thread.</li>
 *   <li>{@code RestClient.Builder}: the library adds the {@code X-Trace-Id} header to the call, so the other
 *       service logs the same id.</li>
 *   <li>{@link Try}: a call that fails is a value, not an exception that reaches the customer who was just
 *       created.</li>
 * </ul>
 *
 * @author Java Universe
 */
@Component
public class HttpCustomerNotifier implements CustomerNotifier {

    /** The logger. */
    private static final Logger LOG = LoggerFactory.getLogger(HttpCustomerNotifier.class);

    /** The client, built from the builder that Spring Boot customizes, so it has the trace header. */
    private final RestClient client;

    /** The environment, where the address of the other service is read each time, so it can be empty. */
    private final Environment environment;

    /**
     * Creates the notifier.
     *
     * @param builder the builder of the clients, which the library customizes
     * @param environment the environment with the address of the other service
     */
    public HttpCustomerNotifier(RestClient.Builder builder, Environment environment) {
        this.client = builder.build();
        this.environment = environment;
    }

    /**
     * Sends the notice, in another thread. It does nothing if no address is configured, and logs a warning if the
     * call fails.
     *
     * @param customer the new customer
     */
    @Async
    @Override
    public void customerCreated(Customer customer) {
        String url = environment.getProperty("example.notifications.url", "");
        if (url.isBlank()) {
            LOG.debug("No notifications address is set, the notice of customer {} is not sent", customer.id());
            return;
        }
        Try.of(() -> client.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                        .body(new NotificationRequest(customer.id(), customer.email()))
                        .retrieve().toBodilessEntity())
                .onSuccess(response -> LOG.info("Notice of customer {} sent: {}", customer.id(),
                        response.getStatusCode()))
                .onFailure(error -> LOG.warn("Notice of customer {} not sent: {}", customer.id(),
                        error.getMessage()));
    }
}
