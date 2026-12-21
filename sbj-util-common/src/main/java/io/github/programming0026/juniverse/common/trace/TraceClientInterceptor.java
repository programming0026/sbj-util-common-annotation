package io.github.programming0026.juniverse.common.trace;

import io.github.programming0026.juniverse.common.util.Constants;
import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * Adds the trace id of the current thread to the calls that a {@code RestClient} makes, so the service that
 * receives them can keep the same id in its logs. The header is not touched when the
 * call already has it, and nothing is added when the thread has no trace id.
 * {@code @EnableTrace} adds it to the builders that Spring Boot creates; it can also be added by hand with
 * {@code builder.requestInterceptor(new TraceClientInterceptor("X-Trace-Id"))}. {@code RestTemplate} is
 * deprecated for removal in Spring Framework 8, so it is not configured; the interceptor can still be added to
 * one by hand.
 *
 * @author Java Universe
 */
public class TraceClientInterceptor implements ClientHttpRequestInterceptor {

	/** Name of the header that carries the trace identifier. */
	private final String traceName;

	/**
	 * Instantiates the interceptor.
	 *
	 * @param traceName the name of the header that carries the trace identifier
	 */
	public TraceClientInterceptor(String traceName) {
		this.traceName = traceName;
	}

	/**
	 * The name of the header that carries the trace identifier.
	 *
	 * @return the name of the header
	 */
	public String traceName() {
		return traceName;
	}

	/**
	 * Adds the trace header and sends the call.
	 *
	 * @param request the call
	 * @param body the body of the call
	 * @param execution the rest of the chain
	 * @return the response
	 * @throws IOException if the call fails
	 */
	@Override
	public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
			throws IOException {
		String traceId = MDC.get(Constants.TRACE_TX);
		if (traceId != null && !request.getHeaders().containsHeader(traceName)) {
			request.getHeaders().set(traceName, traceId);
		}
		return execution.execute(request, body);
	}
}
