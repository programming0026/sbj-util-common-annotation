package io.github.programming0026.juniverse.common.trace;

import io.github.programming0026.juniverse.common.util.Constants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Filter that gives each request a trace id, reuses a valid one that comes from the client, and returns it in the
 * response.
 *
 * @author Java Universe
 */
public class TraceFilter extends OncePerRequestFilter {
	/** The values accepted as trace id when they come from the client. */
	private static final Pattern VALID_TRACE = Pattern.compile("[A-Za-z0-9._:\\-]{1,128}");

	/** Request attribute that keeps the trace id, so the later dispatches of the request reuse it. */
	public static final String TRACE_ATTRIBUTE = TraceFilter.class.getName() + ".TRACE_ID";

	/** Name of the header that carries the trace identifier. */
	private final String traceName;

	/**
	 * Checks that a trace id received from the client is safe to log and to send back: it must be made of
	 * letters, digits, dots, hyphens, underscores or colons, and be at most 128 characters long.
	 *
	 * @param value the received value
	 * @return true, if the value can be used as trace id
	 */
	private boolean isValid(String value) {
		return value != null && VALID_TRACE.matcher(value).matches();
	}

	/**
	 * The trace id of a request: the one that an earlier dispatch of the same request already gave, else the
	 * one that the client sent, else a new one.
	 *
	 * @param request the request
	 * @return the trace id
	 */
	private String traceIdOf(HttpServletRequest request) {
		if (request.getAttribute(TRACE_ATTRIBUTE) instanceof String known) {
			return known;
		}
		String tx = request.getHeader(traceName);
		return isValid(tx) ? tx : UUID.randomUUID().toString();
	}

	/**
	 * Instantiates a new trace filter.
	 *
	 * @param traceName the name of the header that carries the trace identifier
	 */
	public TraceFilter(String traceName) {
		this.traceName = traceName;
	}

	/**
	 * Also runs on the dispatch that Spring MVC makes when the result of an asynchronous request is ready,
	 * for example a {@code DeferredResult} or a {@code Callable}. The filter of the first dispatch has
	 * already cleaned the MDC by then, and the errors of that result are handled in this second dispatch.
	 *
	 * @return false, so the asynchronous dispatches are filtered too
	 */
	@Override
	protected boolean shouldNotFilterAsyncDispatch() {
		return false;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String tx = traceIdOf(request);
		request.setAttribute(TRACE_ATTRIBUTE, tx);
		MDC.put(Constants.TRACE_TX, tx);
		response.setHeader(traceName, tx);
		try {
			filterChain.doFilter(request, response);
		} finally {
			MDC.remove(Constants.TRACE_TX);
		}
	}
}
