package io.github.programming0026.juniverse.common.reqres;

import io.github.programming0026.juniverse.common.util.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.PathContainer;
import org.springframework.util.StringUtils;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import org.springframework.web.util.pattern.PatternParseException;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes the request and response log lines, masking the configured fields, headers and url parameters.
 *
 * @author Java Universe
 */
public class ReqResService {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(ReqResService.class);

	/** Parser of the excluded url patterns. */
	private static final PathPatternParser PARSER = new PathPatternParser();

	/** The json data masker. */
	private final JsonDataMasker jsonDataMasker;

	/** The compiled excluded url patterns. */
	private final Map<String, PathPattern> patterns = new ConcurrentHashMap<>();

	/** The patterns that already produced a warning. */
	private final Set<String> warned = ConcurrentHashMap.newKeySet();

	/**
	 * Instantiates a new request response service.
	 *
	 * @param jsonDataMasker the json data masker
	 */
	public ReqResService(JsonDataMasker jsonDataMasker) {
		this.jsonDataMasker = jsonDataMasker;
	}

	/**
	 * Prints the log req res.
	 *
	 * @param data the data
	 */
	public void printLogReqRes(ReqResProperties data) {
		printLogRequest(data);

		printLogResponse(data);
	}

	/**
	 * Prints the log request.
	 *
	 * @param data the request response data
	 */
	private void printLogRequest(ReqResProperties data) {
		if (isLoggable(data.excludeUrls(), data.path())) {
			try {
				String requestURL = getUrl(data);
				Map<String, String> headers =
						maskHeaders(data.requestHeaders(), data.hideHeaders());
				String request = maskBody(data.requestBody(), data.hideRequestFields());

				LOG.info("REQUEST - Ip: {} | Method: {} | Url: {} | Headers:{} | Body:{}",
						data.remoteAddress(),
						data.method(),
						requestURL,
						headers,
						request);

			} catch (Exception ex) {
				LOG.error("Error-Request: {}", ex.getMessage());
			}
		}
	}

	/**
	 * Prints the log response.
	 *
	 * @param data the request response data
	 */
	private void printLogResponse(ReqResProperties data) {
		if (isLoggable(data.excludeUrls(), data.path())) {
			try {
				Map<String, String> headers =
						maskHeaders(data.responseHeaders(), data.hideHeaders());
				String response = maskBody(data.responseBody(), data.hideResponseFields());
				LOG.info("RESPONSE - Status:{} | Headers:{} | Body:{}",
						data.status(),
						headers,
						response);

			} catch (Exception ex) {
				LOG.error("Error-Response: {}", ex.getMessage());
			}
		}
	}

	/**
	 * Masks the value of the sensitive fields of a body.
	 *
	 * @param body the body
	 * @param hideFields the names of the fields to mask, may be null
	 * @return the body with the sensitive values masked, or the same body if there is nothing to mask
	 */
	private String maskBody(String body, String[] hideFields) {
		if (hideFields == null || hideFields.length == 0) {
			return body;
		}
		return jsonDataMasker.hideFields(body, hideFields);
	}

	/**
	 * Masks the value of the sensitive headers. The names are compared ignoring case.
	 *
	 * @param headers the headers
	 * @param hideHeaders the names of the headers to mask, may be null
	 * @return a copy with the sensitive values masked, or the same headers if there is nothing to mask
	 */
	private Map<String, String> maskHeaders(Map<String, String> headers, String[] hideHeaders) {
		if (headers == null || hideHeaders == null || hideHeaders.length == 0) {
			return headers;
		}
		Set<String> hidden = Arrays.stream(hideHeaders)
				.filter(Objects::nonNull)
				.map(name -> name.toLowerCase(Locale.ROOT))
				.collect(Collectors.toSet());
		Map<String, String> masked = new LinkedHashMap<>();
		headers.forEach((name, value) -> {
			boolean sensitive = name != null && hidden.contains(name.toLowerCase(Locale.ROOT));
			masked.put(name, sensitive ? Constants.MASK_VALUE : value);
		});
		return masked;
	}

	/**
	 * Gets the url.
	 *
	 * @param req the req
	 * @return the url
	 */
	private String getUrl(ReqResProperties req) {
		return Stream.of(req.path(), maskQuery(req.query(), req.hideParams()))
				.filter(StringUtils::hasText)
				.collect(Collectors.joining("?"));
	}

	/**
	 * Masks the value of the sensitive query parameters. The names are decoded and compared ignoring case.
	 *
	 * @param query the query string
	 * @param hideParams the names of the parameters to mask, may be null
	 * @return the query with the sensitive values masked, or the same query if there is nothing to mask
	 */
	private String maskQuery(String query, String[] hideParams) {
		if (!StringUtils.hasText(query) || hideParams == null || hideParams.length == 0) {
			return query;
		}
		Set<String> hidden = Arrays.stream(hideParams)
				.filter(Objects::nonNull)
				.map(name -> name.toLowerCase(Locale.ROOT))
				.collect(Collectors.toSet());
		return Arrays.stream(query.split("&", -1))
				.map(param -> {
					int equals = param.indexOf('=');
					if (equals < 0) {
						return param;
					}
					String name = decode(param.substring(0, equals)).toLowerCase(Locale.ROOT);
					if (!hidden.contains(name)) {
						return param;
					}
					return param.substring(0, equals + 1) + Constants.MASK_VALUE;
				})
				.collect(Collectors.joining("&"));
	}

	/**
	 * Decodes a query parameter name. An invalid encoding is returned as it came.
	 *
	 * @param name the name
	 * @return the decoded name
	 */
	private String decode(String name) {
		try {
			return URLDecoder.decode(name, StandardCharsets.UTF_8);
		} catch (IllegalArgumentException ex) {
			return name;
		}
	}

	/**
	 * Checks if the request must be logged. Every request is logged unless its URI contains
	 * one of the exclusion patterns; blank patterns are ignored.
	 *
	 * @param excludeUrls the patterns of the URLs that must not be logged, may be null or empty
	 * @param requestURI the request URI
	 * @return true, if the request must be logged
	 */
	private boolean isLoggable(String[] excludeUrls, final String requestURI) {
		if (!StringUtils.hasText(requestURI)) {
			return false;
		}

		if (excludeUrls == null) {
			return true;
		}

		return Arrays.stream(excludeUrls)
				.filter(StringUtils::hasText)
				.noneMatch(pattern -> isExcluded(pattern, requestURI));
	}

	/**
	 * Checks a path against one exclusion. A value without {@code /} or {@code *} is a deprecated substring.
	 *
	 * @param pattern the path pattern, or the deprecated substring
	 * @param requestURI the request URI
	 * @return true, if the path is excluded
	 */
	private boolean isExcluded(String pattern, String requestURI) {
		if (!pattern.contains("/") && !pattern.contains("*")) {
			warnOnce(pattern, "Excluded url '{}' is a substring, use a path pattern such as '/**/{}/**'");
			return requestURI.contains(pattern);
		}
		try {
			PathPattern compiled = patterns.computeIfAbsent(pattern, PARSER::parse);
			return compiled.matches(PathContainer.parsePath(requestURI));
		} catch (PatternParseException ex) {
			warnOnce(pattern, "Excluded url '{}' is not a valid path pattern, used as a substring");
			return requestURI.contains(pattern);
		}
	}

	/**
	 * Logs a warning the first time that a pattern is found.
	 *
	 * @param pattern the pattern
	 * @param message the message, with the pattern as argument
	 */
	private void warnOnce(String pattern, String message) {
		if (warned.add(pattern)) {
			LOG.warn(message, pattern, pattern);
		}
	}
}
