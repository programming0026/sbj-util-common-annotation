package io.github.programming0026.juniverse.common.integration;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.programming0026.juniverse.common.autoconfigure.Benchmark;
import io.github.programming0026.juniverse.common.autoconfigure.EnableBenchmark;
import io.github.programming0026.juniverse.common.autoconfigure.EnableException;
import io.github.programming0026.juniverse.common.autoconfigure.EnableJackson;
import io.github.programming0026.juniverse.common.autoconfigure.EnableRequestResponse;
import io.github.programming0026.juniverse.common.autoconfigure.EnableSwagger;
import io.github.programming0026.juniverse.common.autoconfigure.EnableTrace;
import io.github.programming0026.juniverse.common.benchmark.BenchmarkService;
import io.github.programming0026.juniverse.common.exception.ServiceException;
import io.github.programming0026.juniverse.common.reqres.ReqResService;
import io.github.programming0026.juniverse.common.util.Constants;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Starts a real Spring context with every {@code @Enable...} annotation of the library and
 * checks the behaviour through HTTP requests.
 *
 * @author Java Universe
 */
@SpringBootTest(classes = IntegrationTest.TestApp.class, properties = "app.name=Integration API")
@AutoConfigureMockMvc
class IntegrationTest {

	/**
	 * Application with every annotation of the library.
	 */
	@SpringBootConfiguration
	@EnableAutoConfiguration
	@EnableTrace
	@EnableException(timeZone = "Asia/Tokyo")
	@EnableJackson
	@EnableBenchmark
	@EnableRequestResponse(hideFields = {"password", "token"})
	@EnableSwagger(title = "${app.name}")
	@EnableAsync
	@Import({ApiController.class, CustomerController.class, Worker.class, AsyncWorker.class})
	static class TestApp {
	}

	/** Runs in the executor of {@code @Async} and tells which trace id it sees there. */
	public static class AsyncWorker {
		/**
		 * Gives back the trace id that the thread of the task sees.
		 */
		@Async
		public CompletableFuture<String> traceSeenByTheTask() {
			return CompletableFuture.completedFuture(MDC.get(Constants.TRACE_TX));
		}
	}

	/**
	 * Class that the benchmark aspect measures.
	 */
	@Benchmark
	public static class Worker {
		/**
		 * The method that is measured.
		 */
		public String work() {
			return "done";
		}
	}

	/**
	 * Controller with the endpoints that the tests call.
	 */
	@RestController
	@RequestMapping("/api")
	public static class ApiController {
		/** The measured worker. */
		private final Worker worker;

		/**
		 * Creates the controller with its worker.
		 */
		public ApiController(Worker worker) {
			this.worker = worker;
		}

		/**
		 * Answers 200 with the result of the worker.
		 */
		@GetMapping("/ok")
		public Map<String, Object> ok() {
			return Map.of("result", worker.work());
		}

		/**
		 * Answers with a conflict that another thread sets later.
		 */
		@GetMapping("/late-conflict")
		public DeferredResult<String> lateConflict() {
			DeferredResult<String> result = new DeferredResult<>();
			CompletableFuture.runAsync(() ->
					result.setErrorResult(new ServiceException(HttpStatus.CONFLICT, "late")));
			return result;
		}

		/**
		 * Fails with a service exception of status 409.
		 */
		@GetMapping("/conflict")
		public String conflict() {
			throw new ServiceException(HttpStatus.CONFLICT, "already exists");
		}

		/**
		 * Fails with an exception that nobody expects.
		 */
		@GetMapping("/boom")
		public String boom() {
			throw new IllegalStateException("secret internal detail");
		}

		/**
		 * Gives back a number, to test a path variable of the wrong type.
		 */
		@GetMapping("/number/{value}")
		public Integer number(@PathVariable Integer value) {
			return value;
		}

		/**
		 * Answers a token for some credentials, to test the masking of the logs.
		 */
		@PostMapping("/login")
		public Map<String, String> login(@RequestBody Map<String, String> credentials) {
			return Map.of("token", "jwt-value-123", "user", credentials.get("user"));
		}
	}

	/**
	 * Controller that the examples file of the OpenAPI document is applied to.
	 */
	@RestController
	@RequestMapping("/customers")
	@Tag(name = "customers")
	public static class CustomerController {
		/**
		 * Answers 201 with the same data that it receives.
		 */
		@PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
		@ResponseStatus(HttpStatus.CREATED)
		public Map<String, String> create(@RequestBody Map<String, String> body) {
			return body;
		}
	}

	/** Client that calls the application without a server. */
	@Autowired
	private MockMvc mockMvc;

	/** Bean whose method runs in the executor of {@code @Async}. */
	@Autowired
	private AsyncWorker asyncWorker;

	/** The Spring context. */
	@Autowired
	private ApplicationContext context;

	/** Appender that collects the logs of the tests. */
	private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
	/** Logger of the request and response service. */
	private final Logger reqResLogger = (Logger) LoggerFactory.getLogger(ReqResService.class);
	/** Logger of the benchmark service. */
	private final Logger benchmarkLogger = (Logger) LoggerFactory.getLogger(BenchmarkService.class);

	/**
	 * Starts to collect the logs of the request and response and of the benchmark.
	 */
	@BeforeEach
	void captureLogs() {
		logs.start();
		reqResLogger.addAppender(logs);
		benchmarkLogger.addAppender(logs);
	}

	/**
	 * Stops collecting the logs and empties them.
	 */
	@AfterEach
	void releaseLogs() {
		reqResLogger.detachAppender(logs);
		benchmarkLogger.detachAppender(logs);
		logs.stop();
		logs.list.clear();
	}

	/**
	 * Waits for the request logger thread to write the events, since it logs after the response is sent.
	 * Exceptions are ignored while polling because the appender list is written by another thread.
	 */
	private List<ILoggingEvent> awaitLogs(Predicate<ILoggingEvent> filter, int expected) {
		return await().atMost(Duration.ofSeconds(5)).pollInterval(Duration.ofMillis(50)).ignoreExceptions()
				.until(() -> List.copyOf(logs.list).stream().filter(filter).toList(),
						found -> found.size() >= expected);
	}

	/**
	 * Returns the trace id, logs the request and measures the call.
	 */
	@Test
	void successfulRequestCarriesTheTraceIdAndIsBenchmarked() throws Exception {
		mockMvc.perform(get("/api/ok").header("X-Trace-Id", "trace-123"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Trace-Id", "trace-123"))
				.andExpect(jsonPath("$.result").value("done"));

		assertThat(awaitLogs(event -> event.getFormattedMessage().startsWith("BENCHMARK"), 1)).isNotEmpty();
		List<ILoggingEvent> reqRes = awaitLogs(event -> event.getFormattedMessage().startsWith("REQUEST"), 1);
		assertThat(reqRes.getFirst().getMDCPropertyMap()).containsEntry("TRACE_TX", "trace-123");
	}

	/**
	 * Generates a trace id when it is missing and replaces the ones that are unsafe.
	 */
	@Test
	void generatesATraceIdAndReplacesUnsafeOnes() throws Exception {
		MvcResult generated = mockMvc.perform(get("/api/ok")).andReturn();
		MvcResult unsafe = mockMvc.perform(get("/api/ok").header("X-Trace-Id", "bad value;<x>")).andReturn();

		assertThat(generated.getResponse().getHeader("X-Trace-Id")).matches("[0-9a-f-]{36}");
		assertThat(unsafe.getResponse().getHeader("X-Trace-Id")).matches("[0-9a-f-]{36}");
	}

	/**
	 * Answers a service exception with its status and the trace id.
	 */
	@Test
	void serviceExceptionsUseTheirStatusAndIncludeTheTrace() throws Exception {
		mockMvc.perform(get("/api/conflict").header("X-Trace-Id", "t-409"))
				.andExpect(status().isConflict())
				.andExpect(header().string("X-Trace-Id", "t-409"))
				.andExpect(jsonPath("$.message").value("already exists"))
				.andExpect(jsonPath("$.path").value("/api/conflict"))
				.andExpect(jsonPath("$.trace").value("t-409"))
				.andExpect(jsonPath("$.timestamp").value(org.hamcrest.Matchers.matchesPattern(
						"\\d{4}-\\d{2}-\\d{2}T[\\d:.]+\\+09:00")));
	}

	/**
	 * Keeps the client status of the errors raised by Spring MVC.
	 */
	@Test
	void springMvcErrorsKeepTheirClientStatus() throws Exception {
		mockMvc.perform(get("/api/missing")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("Not Found"));
		mockMvc.perform(post("/api/ok")).andExpect(status().isMethodNotAllowed())
				.andExpect(header().exists("Allow"));
		mockMvc.perform(get("/api/number/abc")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("The parameter 'value' must be of type Integer"));
		mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON).content("{bad"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("The request body is missing or malformed"));
	}

	/**
	 * Reports an unexpected error as a generic 500.
	 */
	@Test
	void unexpectedErrorsAreReportedAsGenericServerErrors() throws Exception {
		mockMvc.perform(get("/api/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.message").value("An internal server error has occurred"))
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("secret"))));
	}

	/**
	 * Masks the sensitive data in the logs of the request and the response.
	 */
	@Test
	void sensitiveDataIsMaskedInTheRequestAndResponseLogs() throws Exception {
		mockMvc.perform(request(HttpMethod.POST, "/api/login?token=url-secret&debug=1")
						.header("Authorization", "Bearer header-secret")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"user\":\"ana\",\"password\":\"body-secret\"}"))
				.andExpect(status().isOk());

		List<ILoggingEvent> events = awaitLogs(event -> {
			String message = event.getFormattedMessage();
			return message.startsWith("REQUEST") || message.startsWith("RESPONSE");
		}, 2);
		String text = events.stream().map(ILoggingEvent::getFormattedMessage).collect(Collectors.joining("\n"));

		assertThat(text).doesNotContain("url-secret").doesNotContain("header-secret")
				.doesNotContain("body-secret").doesNotContain("jwt-value-123");
		assertThat(text).contains("token=********").contains("debug=1").contains("\"user\":\"ana\"");
	}

	/**
	 * Does not log the excluded URLs.
	 */
	@Test
	void excludedUrlsAreNotLogged() throws Exception {
		mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
		mockMvc.perform(get("/api/ok?marker=visible")).andExpect(status().isOk());

		List<ILoggingEvent> events = awaitLogs(event -> event.getFormattedMessage().contains("marker=visible"), 1);
		assertThat(events).isNotEmpty();
		assertThat(logs.list).noneMatch(event -> event.getFormattedMessage().contains("/v3/api-docs"));
	}

	/**
	 * Builds the OpenAPI document with its info, servers, examples and error schema.
	 */
	@Test
	void openApiDocumentIsBuiltWithTheConfiguredInfoAndTheExamplesFile() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Integration API"))
				.andExpect(jsonPath("$.servers[0].url").exists())
				.andExpect(jsonPath("$.paths['/customers'].post.requestBody.content['application/json']"
						+ ".examples.NEW_CUSTOMER.value.name").value("Ana Torres"))
				.andExpect(jsonPath("$.paths['/customers'].post.responses['201']"
						+ ".content['application/json'].examples.CREATED").exists())
				.andExpect(jsonPath("$.paths['/customers'].post.responses['409']"
						+ ".content['application/json'].examples.EMAIL_ALREADY_EXISTS").exists())
				.andExpect(jsonPath("$.paths['/customers'].post.responses['400']"
						+ ".content['application/json'].examples.INVALID_DATA").exists())
				.andExpect(jsonPath("$.paths['/customers'].post.responses['400']"
						+ ".content['application/json'].schema['$ref']")
						.value("#/components/schemas/ServiceErrorResponse"))
				.andExpect(jsonPath("$.components.schemas.ServiceErrorResponse.properties.trace").exists())
				.andExpect(jsonPath("$.components.schemas.ServiceErrorResponse.required").isArray());
	}

	/**
	 * Keeps the trace id of the client in the error of an asynchronous result, which is handled in a second dispatch.
	 */
	@Test
	void anErrorOfAnAsyncResultKeepsTheTraceIdOfTheClient() throws Exception {
		MvcResult started = mockMvc.perform(get("/api/late-conflict").header("X-Trace-Id", "async-123")).andReturn();
		assertThat(started.getRequest().isAsyncStarted()).isTrue();

		mockMvc.perform(asyncDispatch(started))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.trace").value("async-123"));
	}

	/**
	 * Uses the same generated trace id in the header of the response and in the error of an asynchronous result.
	 */
	@Test
	void anErrorOfAnAsyncResultKeepsTheGeneratedTraceId() throws Exception {
		MvcResult started = mockMvc.perform(get("/api/late-conflict")).andReturn();
		String generated = started.getResponse().getHeader("X-Trace-Id");

		mockMvc.perform(asyncDispatch(started))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.trace").value(generated));
		assertThat(generated).isNotBlank();
	}

	/**
	 * Carries the trace id to the thread that runs an {@code @Async} method.
	 */
	@Test
	void anAsyncMethodSeesTheTraceIdOfTheCaller() throws Exception {
		MDC.put(Constants.TRACE_TX, "caller-trace");
		try {
			assertThat(asyncWorker.traceSeenByTheTask().get(5, TimeUnit.SECONDS)).isEqualTo("caller-trace");
		} finally {
			MDC.remove(Constants.TRACE_TX);
		}
	}

	/**
	 * Registers the object mapper of the library, which writes ISO dates.
	 */
	@Test
	void jacksonMapperOfTheLibraryIsRegisteredAndWritesIsoDates() {
		ObjectMapper mapper =
				context.getBean("customObjectMapper", ObjectMapper.class);

		assertThat(mapper.writeValueAsString(java.time.LocalDate.of(2024, 1, 2))).isEqualTo("\"2024-01-02\"");
	}
}
