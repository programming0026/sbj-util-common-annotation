package io.github.programming0026.juniverse.example;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.Level;
import ch.qos.logback.core.read.ListAppender;
import io.github.programming0026.juniverse.example.customer.infrastructure.notification.HttpCustomerNotifier;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shows what {@code Try} is for in the notifier: when the other service is down, the customer is still created
 * and the failure is only a warning in the log.
 *
 * @author Java Universe
 */
@SpringBootTest(properties = "example.notifications.url=http://localhost:1/api/notifications")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NoticeFailureTest {

    /** Client that calls the application without a server. */
    @Autowired
    private MockMvc mockMvc;

    /**
     * Creates the customer even though the notice cannot be delivered, and warns about it.
     */
    @Test
    void aNoticeThatFailsDoesNotFailTheRequest() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(HttpCustomerNotifier.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
        try {
            mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"Down\",\"email\":\"down@example.com\",\"taxId\":\"TOAA800101ABC\"}"))
                    .andExpect(status().isCreated());

            ILoggingEvent warning = await().atMost(Duration.ofSeconds(10)).until(
                    () -> logs.list.stream().filter(event -> event.getLevel() == Level.WARN).findFirst().orElse(null),
                    event -> event != null);
            assertThat(warning.getFormattedMessage()).contains("not sent");
        } finally {
            logger.detachAppender(logs);
        }
    }
}
