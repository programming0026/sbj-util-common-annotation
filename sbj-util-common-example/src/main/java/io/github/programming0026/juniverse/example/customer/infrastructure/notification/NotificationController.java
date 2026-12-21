package io.github.programming0026.juniverse.example.customer.infrastructure.notification;

import io.github.programming0026.juniverse.common.exception.ServiceException;
import io.github.programming0026.juniverse.common.util.Constants;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays the other service, the one that receives the notices, so the example works alone. In a real system this
 * would be a different application. It keeps the last notices with the trace id that it saw in each one, so it
 * can be checked that the id of the request that created the customer arrived here.
 *
 * <p>A notice is checked before it is kept: the email must be well formed, and a customer is told about once, so a
 * second notice for the same customer is a conflict.
 *
 * @author Java Universe
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    /** How many notices are kept. */
    private static final int KEPT = 50;

    /** The logger. */
    private static final Logger LOG = LoggerFactory.getLogger(NotificationController.class);

    /** A notice that arrived, with the trace id it carried. */
    public record Received(Long customerId, String email, String trace) {
    }

    /** The last notices by customer id, the oldest first. Only the last {@link #KEPT} are remembered. */
    private final Map<Long, Received> received = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Received> eldest) {
            return size() > KEPT;
        }
    };

    /**
     * Receives the notice of a new customer. {@code POST /api/notifications}. It answers with a 400 if the email is
     * not well formed or the id is missing or not positive, and with a 409 if the customer was already notified.
     *
     * @param request the customer that was created
     * @throws ServiceException with status 409 if a notice for that customer was already received
     */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void receive(@Valid @RequestBody NotificationRequest request) {
        String trace = MDC.get(Constants.TRACE_TX);
        synchronized (received) {
            if (received.containsKey(request.customerId())) {
                throw new ServiceException(HttpStatus.CONFLICT,
                        "A notice for customer " + request.customerId() + " was already received");
            }
            received.put(request.customerId(), new Received(request.customerId(), request.email(), trace));
        }
        LOG.info("Notice received for customer {}", request.customerId());
    }

    /**
     * Lists the notices that arrived, to see their trace ids. {@code GET /api/notifications}
     *
     * @return the last notices, the oldest first
     */
    @GetMapping
    public List<Received> list() {
        synchronized (received) {
            return new ArrayList<>(received.values());
        }
    }
}
