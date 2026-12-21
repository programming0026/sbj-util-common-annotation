package io.github.programming0026.juniverse.common.integration;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.programming0026.juniverse.common.autoconfigure.EnableException;
import io.github.programming0026.juniverse.common.autoconfigure.EnableJackson;
import io.github.programming0026.juniverse.common.autoconfigure.EnableRequestResponse;
import io.github.programming0026.juniverse.common.autoconfigure.EnableTrace;
import io.github.programming0026.juniverse.common.exception.ServiceException;
import io.github.programming0026.juniverse.common.reqres.ReqResService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArraySet;
import org.slf4j.MDC;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Tests of the requests whose result is ready later, such as a {@code DeferredResult}, against a real server.
 * MockMvc does not follow the servlet container when it dispatches an asynchronous result, so these cases
 * need Tomcat.
 *
 * @author Java Universe
 */
@SpringBootTest(classes = AsyncRequestTest.TestApp.class,
		webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AsyncRequestTest {

	/**
	 * Application with the annotations of the library that matter for asynchronous requests.
	 */
	@SpringBootConfiguration
	@EnableAutoConfiguration
	@EnableTrace
	@EnableException
	@EnableJackson
	@EnableRequestResponse
	@EnableScheduling
	@Import({ LateController.class, Ticker.class })
	static class TestApp {
	}

	/**
	 * Controller whose results are ready after the thread of the request has returned.
	 */
	@RestController
	@RequestMapping("/late")
	private static class LateController {
		/**
		 * Answers with a result that another thread sets later.
		 */
		@GetMapping("/ok")
		DeferredResult<Map<String, String>> ok() {
			DeferredResult<Map<String, String>> result = new DeferredResult<>();
			CompletableFuture.runAsync(() -> result.setResult(Map.of("result", "done")));
			return result;
		}

		/**
		 * Answers with an error that another thread sets later.
		 */
		@GetMapping("/conflict")
		DeferredResult<String> conflict() {
			DeferredResult<String> result = new DeferredResult<>();
			CompletableFuture.runAsync(() ->
					result.setErrorResult(new ServiceException(HttpStatus.CONFLICT, "late")));
			return result;
		}

		/**
		 * Answers with a result that nobody sets, so the request ends by timeout.
		 */
		@GetMapping("/timeout")
		DeferredResult<String> timeout() {
			return new DeferredResult<>(300L);
		}

		/**
		 * Answers with the result of a {@code Callable}, which runs in another thread.
		 */
		@GetMapping("/callable")
		Callable<Map<String, String>> callable() {
			return () -> Map.of("result", "callable");
		}
	}

	/**
	 * Scheduled method that records the trace id it runs with.
	 */
	private static class Ticker {
		/** Trace ids seen by the runs of the scheduled method. */
		static final CopyOnWriteArraySet<String> SEEN = new CopyOnWriteArraySet<>();

		/**
		 * Records the trace id of this run.
		 */
		@Scheduled(fixedDelay = 50)
		void tick() {
			String id = MDC.get("TRACE_TX");
			if (id != null) {
				SEEN.add(id);
			}
		}
	}

	/** Port of the embedded server. */
	@LocalServerPort
	private int port;

	/** Client that calls the embedded server. */
	private final HttpClient client = HttpClient.newHttpClient();

	/** Logger of the request and response service, where the appender is attached. */
	private Logger reqResLogger;

	/** Appender that collects what the request and response service logs. */
	private ListAppender<ILoggingEvent> logs;

	/**
	 * Starts to collect the logs of the request and response service.
	 */
	@BeforeEach
	void captureLogs() {
		logs = new ListAppender<>();
		logs.start();
		reqResLogger = (Logger) LoggerFactory.getLogger(ReqResService.class);
		reqResLogger.addAppender(logs);
	}

	/**
	 * Stops collecting the logs.
	 */
	@AfterEach
	void releaseLogs() {
		reqResLogger.detachAppender(logs);
		logs.stop();
	}

	/**
	 * Calls the server with a GET, and with a trace id header when one is given.
	 */
	private HttpResponse<String> get(String path, String traceId) throws IOException, InterruptedException {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.timeout(Duration.ofSeconds(10));
		if (traceId != null) {
			request.header("X-Trace-Id", traceId);
		}
		return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
	}

	/**
	 * Waits for the logged messages that start with the text, and gives them back.
	 */
	private List<String> messages(String start) {
		return await().atMost(Duration.ofSeconds(5)).ignoreExceptions()
				.until(() -> List.copyOf(logs.list).stream().map(ILoggingEvent::getFormattedMessage)
						.filter(message -> message.startsWith(start)).toList(), found -> !found.isEmpty());
	}

	/**
	 * Sends the body of a result that was ready later.
	 */
	@Test
	void aDeferredResultReachesTheClient() throws Exception {
		HttpResponse<String> response = get("/late/ok", "late-ok");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"result\":\"done\"");
		assertThat(response.headers().firstValue("X-Trace-Id")).contains("late-ok");
	}

	/**
	 * Sends the body of a {@code Callable}, which is also dispatched again when it ends.
	 */
	@Test
	void aCallableReachesTheClient() throws Exception {
		HttpResponse<String> response = get("/late/callable", null);

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"result\":\"callable\"");
	}

	/**
	 * Keeps the trace id of the client in the error of a result that was ready later.
	 */
	@Test
	void aLateErrorKeepsTheTraceIdOfTheClient() throws Exception {
		HttpResponse<String> response = get("/late/conflict", "late-409");

		assertThat(response.statusCode()).isEqualTo(409);
		assertThat(response.body()).contains("\"trace\":\"late-409\"", "\"message\":\"late\"");
	}

	/**
	 * Uses the generated trace id in the header and in the error of a result that was ready later.
	 */
	@Test
	void aLateErrorKeepsTheGeneratedTraceId() throws Exception {
		HttpResponse<String> response = get("/late/conflict", null);

		String generated = response.headers().firstValue("X-Trace-Id").orElse("");
		assertThat(generated).isNotBlank();
		assertThat(response.body()).contains("\"trace\":\"" + generated + "\"");
	}

	/**
	 * Logs the real response of a request whose result was ready later, not the empty one of the first dispatch.
	 */
	@Test
	void theLoggedResponseOfADeferredResultIsTheRealOne() throws Exception {
		get("/late/ok", "late-log");

		List<String> responses = messages("RESPONSE");
		assertThat(responses).hasSize(1);
		assertThat(responses.getFirst()).contains("Status:200", "\"result\":\"done\"");
		assertThat(messages("REQUEST")).hasSize(1);
	}

	/**
	 * Ends a request whose result never arrives by timeout: the client gets a 503 with its trace id, and the
	 * response is logged once.
	 */
	@Test
	void aRequestThatTimesOutKeepsTheTraceIdAndIsLoggedOnce() throws Exception {
		HttpResponse<String> response = get("/late/timeout", "late-timeout");

		assertThat(response.statusCode()).isEqualTo(503);
		assertThat(response.body()).contains("\"trace\":\"late-timeout\"", "did not answer in time");
		assertThat(response.headers().firstValue("X-Trace-Id")).contains("late-timeout");
		List<String> responses = messages("RESPONSE");
		assertThat(responses).hasSize(1);
		assertThat(responses.getFirst()).contains("Status:503");
	}

	/**
	 * Gives each run of a scheduled method its own trace id, since no request started it.
	 */
	@Test
	void eachRunOfAScheduledMethodHasItsOwnTraceId() {
		await().atMost(Duration.ofSeconds(5)).until(() -> Ticker.SEEN.size() >= 2);

		assertThat(Ticker.SEEN).hasSizeGreaterThanOrEqualTo(2);
	}
}
