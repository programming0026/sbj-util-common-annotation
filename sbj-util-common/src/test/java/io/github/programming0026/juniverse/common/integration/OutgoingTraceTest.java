package io.github.programming0026.juniverse.common.integration;

import io.github.programming0026.juniverse.common.autoconfigure.EnableTrace;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests that the trace id of a request goes in the calls that the service makes to other services, with each
 * of the HTTP clients of Spring. The service calls itself, so the header that arrives can be read.
 *
 * @author Java Universe
 */
@SpringBootTest(classes = OutgoingTraceTest.TestApp.class,
		webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OutgoingTraceTest {

	/**
	 * Application with the trace annotation and a controller that calls the service itself.
	 */
	@SpringBootConfiguration
	@EnableAutoConfiguration
	@EnableTrace
	@Import(CallerController.class)
	static class TestApp {
	}

	/**
	 * Controller with an endpoint that shows the trace header it receives, and others that call it with a client.
	 */
	@RestController
	private static class CallerController {

		/** The environment, where the port of the server is known once the server starts. */
		private final Environment environment;

		/** The builders that Spring Boot customizes. */
		private final RestClient.Builder restClients;

		/** The builder of the web clients that Spring Boot customizes. */
		private final WebClient.Builder webClients;

		/**
		 * Instantiates the controller.
		 *
		 * @param environment the environment
		 * @param restClients the builder of the rest clients
		 * @param webClients the builder of the web clients
		 */
		CallerController(Environment environment, RestClient.Builder restClients, WebClient.Builder webClients) {
			this.environment = environment;
			this.restClients = restClients;
			this.webClients = webClients;
		}

		/**
		 * Address of the service itself.
		 */
		private String base() {
			return "http://localhost:" + environment.getProperty("local.server.port");
		}

		/**
		 * Gives back the trace header of the call, or an empty text if it has none.
		 */
		@GetMapping("/echo")
		String echo(@RequestHeader(value = "X-Trace-Id", required = false) String trace) {
			return trace == null ? "" : trace;
		}

		/**
		 * Calls the echo with a rest client.
		 */
		@GetMapping("/via/restclient")
		String viaRestClient() {
			return restClients.baseUrl(base()).build().get().uri("/echo").retrieve().body(String.class);
		}

		/**
		 * Calls the echo with a rest client that already sets the header.
		 */
		@GetMapping("/via/own-header")
		String viaOwnHeader() {
			return restClients.baseUrl(base()).build().get().uri("/echo").header("X-Trace-Id", "mine")
					.retrieve().body(String.class);
		}

		/**
		 * Calls the echo with a web client, and waits for the answer in the same thread.
		 */
		@GetMapping("/via/webclient")
		String viaWebClient() {
			return webClients.baseUrl(base()).build().get().uri("/echo").retrieve().bodyToMono(String.class).block();
		}
	}

	/** Port of the embedded server. */
	@LocalServerPort
	private int port;

	/** Builder of the rest clients, as an application would receive it. */
	@Autowired
	private RestClient.Builder restClients;

	/**
	 * Calls the server with a GET and the trace id of the client, and gives back the body.
	 */
	private String get(String path, String traceId) throws Exception {
		HttpResponse<String> response = HttpClient.newHttpClient().send(
				HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
						.header("X-Trace-Id", traceId).timeout(Duration.ofSeconds(10)).build(),
				HttpResponse.BodyHandlers.ofString());
		assertThat(response.statusCode()).isEqualTo(200);
		return response.body();
	}

	/**
	 * Sends the trace id of the request in the call of a {@code RestClient}.
	 */
	@Test
	void aRestClientSendsTheTraceId() throws Exception {
		assertThat(get("/via/restclient", "rc-1")).isEqualTo("rc-1");
	}

	/**
	 * Sends the trace id of the request in the call of a {@code WebClient}.
	 */
	@Test
	void aWebClientSendsTheTraceId() throws Exception {
		assertThat(get("/via/webclient", "wc-1")).isEqualTo("wc-1");
	}

	/**
	 * Keeps the header that the call already has, and does not replace it with the trace id.
	 */
	@Test
	void aHeaderThatTheCallAlreadyHasIsKept() throws Exception {
		assertThat(get("/via/own-header", "rc-2")).isEqualTo("mine");
	}

	/**
	 * Adds nothing when the call is made outside of a request, since there is no trace id to send.
	 */
	@Test
	void aCallOutsideOfARequestHasNoTraceHeader() {
		String echoed = restClients.baseUrl("http://localhost:" + port).build().get().uri("/echo")
				.retrieve().body(String.class);

		// The echo answers with an empty body when the call has no trace header
		assertThat(echoed).isNullOrEmpty();
	}
}
