package io.github.programming0026.juniverse.common.trace;

import io.github.programming0026.juniverse.common.autoconfigure.EnableTrace;
import io.github.programming0026.juniverse.common.util.Constants;
import jakarta.servlet.FilterChain;
import io.github.programming0026.juniverse.common.util.LogCapture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests of the trace filter and its configuration.
 *
 * @author Java Universe
 */
class TraceTest {

	/**
	 * Configuration whose header name comes from a placeholder.
	 */
	@EnableTrace(traceName = "${trace.header}")
	private static class App {
	}

	/**
	 * Leaves the MDC empty after each test.
	 */
	@AfterEach
	void clean() {
		MDC.clear();
	}

	/**
	 * Uses the incoming trace id and clears the MDC afterwards.
	 */
	@Test
	void usesIncomingHeaderAndRemovesMdcAfterwards() throws Exception {
		TraceFilter filter = new TraceFilter("X-Trace-Id");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-Trace-Id", "abc");
		MockHttpServletResponse response = new MockHttpServletResponse();
		String[] seen = new String[1];
		FilterChain chain = (req, res) -> seen[0] = MDC.get(Constants.TRACE_TX);

		filter.doFilter(request, response, chain);

		assertThat(seen[0]).isEqualTo("abc");
		assertThat(response.getHeader("X-Trace-Id")).isEqualTo("abc");
		assertThat(MDC.get(Constants.TRACE_TX)).isNull();
	}

	/**
	 * Replaces an incoming trace id that is not safe.
	 */
	@Test
	void replacesUnsafeIncomingIds() throws Exception {
		TraceFilter filter = new TraceFilter("X-Trace-Id");
		String[] unsafe = {"has space", "semi;colon", "<script>", "a".repeat(129), "line\tbreak", "ñandú"};
		for (String value : unsafe) {
			MockHttpServletRequest request = new MockHttpServletRequest();
			request.addHeader("X-Trace-Id", value);
			MockHttpServletResponse response = new MockHttpServletResponse();

			filter.doFilter(request, response, (req, res) -> { });

			assertThat(response.getHeader("X-Trace-Id")).isNotEqualTo(value).matches("[0-9a-f-]{36}");
		}
	}

	/**
	 * Accepts the common formats of a trace id.
	 */
	@Test
	void acceptsCommonTraceIdFormats() throws Exception {
		TraceFilter filter = new TraceFilter("X-Trace-Id");
		String[] valid = {"3d8cba78-ab24-4371-b431-1549dceba3cc", "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
				"req_1.2:3", "a".repeat(128)};
		for (String value : valid) {
			MockHttpServletRequest request = new MockHttpServletRequest();
			request.addHeader("X-Trace-Id", value);
			MockHttpServletResponse response = new MockHttpServletResponse();

			filter.doFilter(request, response, (req, res) -> { });

			assertThat(response.getHeader("X-Trace-Id")).isEqualTo(value);
		}
	}

	/**
	 * Generates an id when the header is missing, keeps it in the response and clears the MDC if the chain fails.
	 */
	@Test
	void generatesIdWhenHeaderIsMissingAndKeepsHeaderOnFailure() {
		TraceFilter filter = new TraceFilter("X-Trace-Id");
		MockHttpServletResponse response = new MockHttpServletResponse();
		FilterChain chain = (req, res) -> {
			throw new jakarta.servlet.ServletException("boom");
		};

		assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest(), response, chain))
				.isInstanceOf(jakarta.servlet.ServletException.class);

		assertThat(response.getHeader("X-Trace-Id")).isNotBlank();
		assertThat(MDC.get(Constants.TRACE_TX)).isNull();
	}

	/**
	 * Runs on the dispatch that Spring MVC makes for the result of an asynchronous request.
	 */
	@Test
	void filtersTheAsyncDispatchToo() {
		assertThat(new TraceFilter("X-Trace-Id").shouldNotFilterAsyncDispatch()).isFalse();
	}

	/**
	 * Keeps the same trace id in every dispatch of a request, also when the client did not send one.
	 */
	@Test
	void everyDispatchOfARequestHasTheSameTraceId() throws Exception {
		TraceFilter filter = new TraceFilter("X-Trace-Id");
		MockHttpServletRequest request = new MockHttpServletRequest();
		String[] seen = new String[2];

		filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> seen[0] = MDC.get(Constants.TRACE_TX));
		filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> seen[1] = MDC.get(Constants.TRACE_TX));

		assertThat(seen[0]).isNotBlank().isEqualTo(seen[1]);
		assertThat(MDC.get(Constants.TRACE_TX)).isNull();
	}

	/**
	 * Registers the decorator that carries the trace id to the threads of the executors.
	 */
	@Test
	void configRegistersTheTaskDecorator() {
		assertThat(new TraceConfig().mdcTaskDecorator()).isInstanceOf(MdcTaskDecorator.class);
	}

	/**
	 * Builds the filter with the highest precedence.
	 */
	@Test
	void configBuildsFilterWithHighestPrecedence() {
		TraceConfig config = new TraceConfig();
		config.setEnvironment(new MockEnvironment().withProperty("trace.header", "X-Custom"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));

		FilterRegistrationBean<TraceFilter> bean = config.traceFilterBean();

		assertThat(bean.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE);
		assertThat(bean.getFilter()).isNotNull();
	}

	/**
	 * Logs one informational message when the annotation is enabled.
	 */
	@Test
	void logsThatTheAnnotationStarted() {
		TraceConfig config = new TraceConfig();
		config.setEnvironment(new MockEnvironment().withProperty("trace.header", "X-Id"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));

		assertThat(LogCapture.infoOf(TraceConfig.class, config::traceFilter)).containsExactly("Enable trace");
	}
}
