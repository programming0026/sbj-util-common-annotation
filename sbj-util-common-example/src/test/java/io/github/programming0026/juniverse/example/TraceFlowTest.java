package io.github.programming0026.juniverse.example;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.jayway.jsonpath.JsonPath;
import io.github.programming0026.juniverse.example.customer.infrastructure.notification.HttpCustomerNotifier;
import io.github.programming0026.juniverse.example.customer.infrastructure.scheduling.CustomerReportJob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Follows a trace id through the places where it used to get lost: another thread ({@code @Async}), a call to
 * another service ({@code RestClient}) and a task that no request started ({@code @Scheduled}). It uses a real
 * server, since the application calls itself over HTTP.
 *
 * @author Java Universe
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "example.notifications.url=http://localhost:${local.server.port}/api/notifications",
        "example.report.initial-delay=PT0S",
        "example.report.delay=PT0.2S"})
@ActiveProfiles("test")
class TraceFlowTest {

    /** Port of the embedded server. */
    @LocalServerPort
    private int port;

    /** Client that calls the application. */
    private final HttpClient client = HttpClient.newHttpClient();

    /** Logger of the notifier, which writes from another thread. */
    private Logger notifierLogger;

    /** Logger of the scheduled job. */
    private Logger jobLogger;

    /** What the notifier logged. */
    private ListAppender<ILoggingEvent> notifierLogs;

    /** What the scheduled job logged. */
    private ListAppender<ILoggingEvent> jobLogs;

    /**
     * Starts to collect the logs of the notifier and of the job.
     */
    @BeforeEach
    void captureLogs() {
        notifierLogs = new ListAppender<>();
        notifierLogs.start();
        notifierLogger = (Logger) LoggerFactory.getLogger(HttpCustomerNotifier.class);
        notifierLogger.addAppender(notifierLogs);
        jobLogs = new ListAppender<>();
        jobLogs.start();
        jobLogger = (Logger) LoggerFactory.getLogger(CustomerReportJob.class);
        jobLogger.addAppender(jobLogs);
    }

    /**
     * Stops collecting the logs.
     */
    @AfterEach
    void releaseLogs() {
        notifierLogger.detachAppender(notifierLogs);
        jobLogger.detachAppender(jobLogs);
        notifierLogs.stop();
        jobLogs.stop();
    }

    /**
     * Sends a request and gives back the status and the body.
     */
    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Creates a customer with the given trace id in the request.
     */
    private HttpResponse<String> createCustomer(String email, String trace) throws Exception {
        String body = "{\"name\":\"Flow\",\"email\":\"" + email + "\",\"taxId\":\"TOAA800101ABC\"}";
        return send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/customers"))
                .header("Content-Type", "application/json").header("X-Trace-Id", trace)
                .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    /**
     * Lists the notices that the other service received, as the JSON that it answers.
     */
    private String receivedNotices() throws Exception {
        return send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/notifications")))
                .body();
    }

    /**
     * The trace id of the request that created the customer arrives at the other service: it crosses the
     * {@code @Async} thread, and then goes out in the header of the {@code RestClient} call.
     */
    @Test
    void theTraceIdOfTheRequestReachesTheOtherService() throws Exception {
        assertThat(createCustomer("flow1@example.com", "flow-1").statusCode()).isEqualTo(201);

        List<String> traces = await().atMost(Duration.ofSeconds(10)).ignoreExceptions().until(
                () -> JsonPath.<List<String>>read(receivedNotices(), "$[?(@.email=='flow1@example.com')].trace"),
                found -> !found.isEmpty());

        assertThat(traces).containsExactly("flow-1");
    }

    /**
     * The logs of the {@code @Async} thread carry the trace id of the request, even though that thread did not
     * handle it.
     */
    @Test
    void theAsyncThreadLogsWithTheTraceIdOfTheRequest() throws Exception {
        createCustomer("flow2@example.com", "flow-2");

        ILoggingEvent sent = await().atMost(Duration.ofSeconds(10)).until(
                () -> notifierLogs.list.stream().filter(event -> event.getFormattedMessage().contains("sent"))
                        .findFirst().orElse(null),
                event -> event != null);

        assertThat(sent.getMDCPropertyMap()).containsEntry("TRACE_TX", "flow-2");
        assertThat(sent.getThreadName()).isNotEqualTo(Thread.currentThread().getName());
    }

    /**
     * Each run of the scheduled job has its own trace id, since no request started it.
     */
    @Test
    void eachRunOfTheScheduledJobHasItsOwnTraceId() {
        List<String> traces = await().atMost(Duration.ofSeconds(10)).until(
                () -> List.copyOf(jobLogs.list).stream().map(event -> event.getMDCPropertyMap().get("TRACE_TX"))
                        .toList(),
                found -> found.size() >= 2);

        assertThat(traces).doesNotContainNull();
        assertThat(traces.get(0)).isNotEqualTo(traces.get(1));
    }
}
