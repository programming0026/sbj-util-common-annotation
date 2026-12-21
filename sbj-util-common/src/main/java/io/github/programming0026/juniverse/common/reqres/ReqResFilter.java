package io.github.programming0026.juniverse.common.reqres;

import io.github.programming0026.juniverse.common.util.Constants;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;
import org.springframework.web.util.WebUtils;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Filter that logs the request and the response of each call, with the sensitive data masked.
 *
 * @author Java Universe
 */
public class ReqResFilter extends OncePerRequestFilter {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(ReqResFilter.class);

	/** Characters that are decoded each time when a body is truncated. */
	private static final int DECODE_CHUNK = 8192;

	/** The attributes. */
	private final AnnotationAttributes attributes;
	/**
	 * The executor for async logging.
	 */
	private final ExecutorService executor = createExecutorService();
	/**
	 * The loggingService.
	 */
	private final ReqResService loggingService;

	public ReqResFilter(AnnotationAttributes attributes, ReqResService loggingService) {
		this.attributes = attributes;
		this.loggingService = loggingService;
	}
	/**
	 * Creates a bounded thread pool executor for async logging.
	 *
	 * @return configured ExecutorService
	 */
	private ExecutorService createExecutorService() {
		ThreadFactory threadFactory = new ThreadFactory() {
			private final AtomicInteger threadNumber = new AtomicInteger(1);

			@Override
			public Thread newThread(Runnable runnable) {
				Thread thread = new Thread(runnable,
						"req-res-logger-" + threadNumber.getAndIncrement());
				thread.setDaemon(true);
				thread.setPriority(Thread.NORM_PRIORITY - 1);
				return thread;
			}
		};

		return new ThreadPoolExecutor(
				2,
				10,
				60L, TimeUnit.SECONDS,
				new LinkedBlockingQueue<>(500),
				threadFactory,
				new ThreadPoolExecutor.CallerRunsPolicy()
		);
	}

	/**
	 * Also runs on the dispatch that Spring MVC makes when the result of an asynchronous request is ready. The
	 * response of that request is not complete until then, so it is logged and sent in that second dispatch.
	 *
	 * @return false, so the asynchronous dispatches are filtered too
	 */
	@Override
	protected boolean shouldNotFilterAsyncDispatch() {
		return false;
	}

	/**
	 * Captures the request and the response, logs them and sends the cached body of the response. When the
	 * request becomes asynchronous it does neither yet: the servlet container dispatches the request again
	 * when the result is ready, and that dispatch finishes the work with the wrappers of the first one. Spring
	 * puts its own wrapper around the response of that dispatch, so the ones of this filter are looked for
	 * inside it.
	 *
	 * @param request the request
	 * @param response the response
	 * @param chain the chain
	 * @throws IOException the IO exception
	 * @throws ServletException the servlet exception
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws IOException, ServletException {

		boolean asyncDispatch = isAsyncDispatch(request);
		ContentCachingRequestWrapper requestWrapper = asyncDispatch
				? WebUtils.getNativeRequest(request, ContentCachingRequestWrapper.class) : null;
		ContentCachingResponseWrapper responseWrapper = asyncDispatch
				? WebUtils.getNativeResponse(response, ContentCachingResponseWrapper.class) : null;
		HttpServletRequest requestToUse = request;
		HttpServletResponse responseToUse = response;
		if (requestWrapper == null) {
			requestWrapper = new ContentCachingRequestWrapper(request, 0);
			requestToUse = requestWrapper;
		}
		if (responseWrapper == null) {
			responseWrapper = new ContentCachingResponseWrapper(response);
			responseToUse = responseWrapper;
		}

		try {

			chain.doFilter(requestToUse, responseToUse);

		} finally {
			if (!request.isAsyncStarted()) {
				ReqResProperties data = createData(requestWrapper, responseWrapper);

				printLog(data);

				responseWrapper.copyBodyToResponse();
			}
		}
	}

	/**
	 * Print log asynchronously.
	 *
	 * @param data the request response data
	 */
	private void printLog(ReqResProperties data) {

		Map<String, String> contextMap = MDC.getCopyOfContextMap();

		executor.execute(() -> {
			MDC.setContextMap(contextMap);
			try {
				this.loggingService.printLogReqRes(data);
			} finally {
				MDC.clear();
			}
		});
	}

	/**
	 * Shutdown executor gracefully when component is destroyed.
	 */
	@PreDestroy
	public void shutdown() {
		try {
			LOG.debug("Shutting down request/response logger executor...");
			executor.shutdown();

			if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
				LOG.debug("Executor did not terminate in 30 seconds, forcing shutdown");
				List<Runnable> droppedTasks = executor.shutdownNow();
				LOG.debug("Dropped {} pending logging tasks", droppedTasks.size());

				if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
					LOG.error("Executor did not terminate after forced shutdown");
				}
			} else {
				LOG.debug("Request/response logger executor shut down successfully");
			}
		} catch (InterruptedException e) {
			LOG.error("Interrupted while waiting for executor termination", e);
			executor.shutdownNow();
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * Create data DTO from request and response wrappers.
	 *
	 * @param requestWrapper the request wrapper
	 * @param responseWrapper the response wrapper
	 * @return the request response data DTO
	 */
	private ReqResProperties createData(ContentCachingRequestWrapper requestWrapper,
						ContentCachingResponseWrapper responseWrapper) {

		Integer maxBodySizeValue = attributes.getNumber("maxBodySize");
		int maxBodySize = maxBodySizeValue == null ?  1048576 : maxBodySizeValue;

		String requestBody = truncateBody(
				requestWrapper.getContentAsByteArray(),
				charsetOf(requestWrapper.getContentType(), requestWrapper.getCharacterEncoding()),
				maxBodySize,
				"REQUEST"
		);

		String responseBody = truncateBody(
				responseWrapper.getContentAsByteArray(),
				charsetOf(responseWrapper.getContentType(), responseWrapper.getCharacterEncoding()),
				maxBodySize,
				"RESPONSE"
		);

		return ReqResProperties.builder()
				.method(requestWrapper.getMethod())
				.path(requestWrapper.getRequestURI())
				.query(requestWrapper.getQueryString())
				.requestHeaders(getHeaders(requestWrapper))
				.requestBody(requestBody)
				.status(responseWrapper.getStatus())
				.responseHeaders(getHeaders(responseWrapper))
				.responseBody(responseBody)
				.remoteAddress(getIp(requestWrapper))
				.excludeUrls(attributes.getStringArray("excludeUrls"))
				.hideRequestFields(merge(attributes.getStringArray("hideFields"),
						attributes.getStringArray("hideRequestFields")))
				.hideResponseFields(merge(attributes.getStringArray("hideFields"),
						attributes.getStringArray("hideResponseFields")))
				.hideHeaders(merge(attributes.getStringArray("hideHeaders"),
						attributes.getStringArray("additionalHideHeaders")))
				.hideParams(merge(attributes.getStringArray("hideParams"),
						attributes.getStringArray("additionalHideParams")))
				.build();
	}

	/**
	 * Joins two lists of names, ignoring case and repetitions.
	 *
	 * @param common the first list
	 * @param specific the names added to it
	 * @return the names, in order of appearance
	 */
	private String[] merge(String[] common, String[] specific) {
		Map<String, String> fields = new LinkedHashMap<>();
		Stream.concat(Arrays.stream(common), Arrays.stream(specific))
				.filter(Objects::nonNull)
				.forEach(field -> fields.putIfAbsent(field.toLowerCase(Locale.ROOT), field));
		return fields.values().toArray(new String[0]);
	}

	/**
	 * Charset used to read a body. The one of the {@code Content-Type} is used only when it says so; the servlet
	 * container answers {@code ISO-8859-1} for a body without charset, which would garble the UTF-8 that JSON
	 * and most APIs use.
	 *
	 * @param contentType the content type of the message, may be null
	 * @param encoding the character encoding that the servlet container reports, may be null
	 * @return the charset of the body, UTF-8 when the content type does not declare one
	 */
	private static Charset charsetOf(String contentType, String encoding) {
		if (contentType != null && encoding != null
				&& contentType.toLowerCase(Locale.ROOT).contains("charset=")) {
			try {
				return Charset.forName(encoding);
			} catch (IllegalArgumentException ex) {
				LOG.debug("Unknown charset '{}', UTF-8 is used", encoding);
			}
		}
		return StandardCharsets.UTF_8;
	}

	/**
	 * Truncate body if it exceeds max size. The size is in bytes, but the cut is made in the last whole
	 * character: a character that would be split is left out, so the text never ends in a broken one.
	 *
	 * @param bodyBytes the body bytes
	 * @param encoding the charset of the body
	 * @param maxBodySize the max body size in bytes
	 * @param type the type (REQUEST or RESPONSE)
	 * @return the truncated body string
	 */
	private String truncateBody(byte[] bodyBytes, Charset encoding, int maxBodySize, String type) {

		if (bodyBytes == null || bodyBytes.length == 0) {
			return "";
		}

		if (maxBodySize <= 0) {
			return new String(bodyBytes, encoding);
		}

		if (bodyBytes.length <= maxBodySize) {
			return new String(bodyBytes, encoding);
		}

		CharsetDecoder decoder = encoding.newDecoder()
				.onMalformedInput(CodingErrorAction.REPLACE)
				.onUnmappableCharacter(CodingErrorAction.REPLACE);
		ByteBuffer input = ByteBuffer.wrap(bodyBytes, 0, maxBodySize);
		// The text is built in small pieces, so the memory follows the size of the text, not its worst case
		StringBuilder output = new StringBuilder();
		CharBuffer chunk = CharBuffer.allocate(DECODE_CHUNK);
		CoderResult result;
		do {
			// The input does not end here, so a character that is cut is not decoded and stays in the input
			result = decoder.decode(input, chunk, false);
			chunk.flip();
			output.append(chunk);
			chunk.clear();
		} while (result.isOverflow());

		int loggedSize = input.position();
		int originalSize = bodyBytes.length;

		LOG.debug("{} body truncated: original size {} bytes, logged {} bytes",
				type, originalSize, loggedSize);

		return output + String.format("%n.. [TRUNCATED: %d bytes remaining, total size: %d bytes]",
				originalSize - loggedSize, originalSize);
	}

	/**
	 * Gets the headers.
	 *
	 * @param res the res
	 * @return the headers
	 */
	private Map<String, String> getHeaders(ContentCachingResponseWrapper res) {
		return res.getHeaderNames().stream()
				.distinct()
				.collect(Collectors.toMap(k -> k,
						k -> Objects.requireNonNullElse(res.getHeader(k), "")));
	}

	/**
	 * Gets the headers.
	 *
	 * @param req the req
	 * @return the headers
	 */
	private Map<String, String> getHeaders(ContentCachingRequestWrapper req) {
		return Collections.list(
						req.getHeaderNames()).stream()
				.collect(Collectors.toMap(k -> k, req::getHeader));
	}

	/**
	 * Gets the ip.
	 *
	 * @param request the request
	 * @return the ip
	 */
	private String getIp(ContentCachingRequestWrapper request) {
		String ip = request.getHeader("X-Forwarded-For");

		if (!StringUtils.hasText(ip) || Constants.UNKNOWN_IP.equalsIgnoreCase(ip)) {
			ip = request.getHeader("Proxy-Client-IP");
		}
		if (!StringUtils.hasText(ip) || Constants.UNKNOWN_IP.equalsIgnoreCase(ip)) {
			ip = request.getHeader("WL-Proxy-Client-IP");
		}
		if (!StringUtils.hasText(ip) || Constants.UNKNOWN_IP.equalsIgnoreCase(ip)) {
			ip = request.getHeader("HTTP_CLIENT_IP");
		}
		if (!StringUtils.hasText(ip) || Constants.UNKNOWN_IP.equalsIgnoreCase(ip)) {
			ip = request.getHeader("HTTP_X_FORWARDED_FOR");
		}
		if (!StringUtils.hasText(ip) || Constants.UNKNOWN_IP.equalsIgnoreCase(ip)) {
			ip = request.getRemoteAddr();
		}

		if (StringUtils.hasText(ip) && ip.contains(",")) {
			ip = ip.split(",")[0].trim();
		}

		return ip;
	}
}
