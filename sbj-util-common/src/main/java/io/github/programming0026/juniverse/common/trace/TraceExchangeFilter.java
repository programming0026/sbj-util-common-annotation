package io.github.programming0026.juniverse.common.trace;

import io.github.programming0026.juniverse.common.util.Constants;
import org.slf4j.MDC;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import reactor.core.publisher.Mono;

/**
 * Adds the trace id of the current thread to the calls that a {@code WebClient} makes. The id is read when the
 * call is subscribed, so it is found when that happens in the thread of the request, as with {@code block()}. A
 * pipeline that subscribes from another thread has no trace id there, and the call goes without it. The header
 * is not touched when the call already has it.
 * {@code @EnableTrace} adds it to the builders that Spring Boot creates; it can also be added by hand with
 * {@code builder.filter(new TraceExchangeFilter("X-Trace-Id"))}.
 *
 * @author Java Universe
 */
public class TraceExchangeFilter implements ExchangeFilterFunction {

	/** Name of the header that carries the trace identifier. */
	private final String traceName;

	/**
	 * Instantiates the filter.
	 *
	 * @param traceName the name of the header that carries the trace identifier
	 */
	public TraceExchangeFilter(String traceName) {
		this.traceName = traceName;
	}

	/**
	 * Adds the trace header and sends the call.
	 *
	 * @param request the call
	 * @param next the rest of the chain
	 * @return the response
	 */
	@Override
	public Mono<ClientResponse> filter(ClientRequest request, ExchangeFunction next) {
		String traceId = MDC.get(Constants.TRACE_TX);
		if (traceId == null || request.headers().containsHeader(traceName)) {
			return next.exchange(request);
		}
		return next.exchange(ClientRequest.from(request).header(traceName, traceId).build());
	}
}
