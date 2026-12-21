package io.github.programming0026.juniverse.common.reqres;

import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests of the service that logs the requests and responses and masks the sensitive data.
 *
 * @author Java Universe
 */
class ReqResServiceTest {

	/** Mock of the masker, to check when it is used. */
	private final JsonDataMasker masker = mock(JsonDataMasker.class);
	/** The service under test. */
	private final ReqResService service = new ReqResService(masker);

	/**
	 * Builds the data of a request and response that the tests change.
	 */
	private ReqResProperties.Builder base() {
		return ReqResProperties.builder()
				.method("POST").path("/orders").query("a=1")
				.requestHeaders(Map.of("h", "v")).requestBody("{\"p\":\"x\"}")
				.status(200).responseHeaders(Map.of()).responseBody("ok")
				.remoteAddress("127.0.0.1").excludeUrls(new String[] {"docs"})
				.hideFields(new String[0]);
	}

	/**
	 * Logs the bodies as they are when no field is hidden.
	 */
	@Test
	void logsWithoutMaskingWhenNoHideFields() {
		service.printLogReqRes(base().build());
		verify(masker, never()).hideFields(any(), any());
	}

	/**
	 * Masks the request body when there are hidden fields.
	 */
	@Test
	void masksRequestWhenHideFieldsPresent() {
		String[] fields = {"p"};
		when(masker.hideFields("{\"p\":\"x\"}", fields)).thenReturn("masked");
		service.printLogReqRes(base().hideFields(fields).build());
		verify(masker).hideFields("{\"p\":\"x\"}", fields);
	}

	/**
	 * Accepts a null list of hidden fields.
	 */
	@Test
	void nullHideFieldsAreAccepted() {
		service.printLogReqRes(base().hideFields(null).query(null).build());
		verify(masker, never()).hideFields(any(), any());
	}

	/**
	 * Does not log the excluded URLs or the requests without a path.
	 */
	@Test
	void doesNotLogExcludedUrlsOrRequestsWithoutPath() {
		String[] fields = {"p"};
		service.printLogReqRes(base().hideFields(fields).path("/docs/index").build());
		service.printLogReqRes(base().hideFields(fields).path("").build());
		service.printLogReqRes(base().hideFields(fields).path(null).build());
		verify(masker, never()).hideFields(any(), any());
	}

	/**
	 * Logs every request when there are no exclusions.
	 */
	@Test
	void logsEverythingWhenThereAreNoExclusions() {
		String[] fields = {"p"};
		service.printLogReqRes(base().hideFields(fields).excludeUrls(null).build());
		service.printLogReqRes(base().hideFields(fields).excludeUrls(new String[0]).build());
		verify(masker, times(2)).hideFields("{\"p\":\"x\"}", fields);
	}

	/**
	 * Ignores the blank exclusion patterns.
	 */
	@Test
	void blankExclusionPatternsAreIgnored() {
		String[] fields = {"p"};
		service.printLogReqRes(base().hideFields(fields).excludeUrls(new String[] {"", "  ", null}).build());
		verify(masker).hideFields("{\"p\":\"x\"}", fields);
	}

	/**
	 * Logs the URLs that match none of the patterns.
	 */
	@Test
	void logsUrlsThatDoNotMatchAnyPattern() {
		String[] fields = {"p"};
		service.printLogReqRes(base().hideFields(fields).excludeUrls(new String[] {"docs", "swagger"}).build());
		verify(masker).hideFields("{\"p\":\"x\"}", fields);
	}

	/**
	 * Masks the sensitive headers of the request and the response.
	 */
	@Test
	void masksSensitiveHeadersInRequestAndResponseLogs() {
		ch.qos.logback.classic.Logger logger =
				(ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(ReqResService.class);
		ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
				new ch.qos.logback.core.read.ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		try {
			Map<String, String> requestHeaders = new java.util.LinkedHashMap<>();
			requestHeaders.put("authorization", "Bearer secret-token");
			requestHeaders.put("Cookie", "session=abc");
			requestHeaders.put("Accept", "application/json");
			service.printLogReqRes(base().requestHeaders(requestHeaders)
					.responseHeaders(Map.of("SET-COOKIE", "session=xyz", "Content-Type", "text/plain"))
					.hideHeaders(new String[] {"Authorization", "cookie", "Set-Cookie", null}).build());
		} finally {
			logger.detachAppender(appender);
		}

		String logs = appender.list.stream().map(ILoggingEvent::getFormattedMessage)
				.collect(java.util.stream.Collectors.joining("\n"));
		assertThat(logs).doesNotContain("secret-token").doesNotContain("session=abc").doesNotContain("session=xyz")
				.contains("authorization=********").contains("Cookie=********").contains("SET-COOKIE=********")
				.contains("Accept=application/json").contains("Content-Type=text/plain");
	}

	/**
	 * Masks the hidden fields of the request and the response bodies.
	 */
	@Test
	void masksHiddenFieldsInRequestAndResponseBodies() {
		ch.qos.logback.classic.Logger logger =
				(ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(ReqResService.class);
		ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
				new ch.qos.logback.core.read.ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		try {
			new ReqResService(new JsonDataMasker()).printLogReqRes(base()
					.requestBody("{\"user\":\"ana\",\"password\":\"p1\"}")
					.responseBody("{\"token\":\"abc\",\"data\":{\"password\":\"p2\"}}")
					.hideFields(new String[] {"password", "token"}).build());
		} finally {
			logger.detachAppender(appender);
		}

		String logs = appender.list.stream().map(ILoggingEvent::getFormattedMessage)
				.collect(java.util.stream.Collectors.joining("\n"));
		assertThat(logs).doesNotContain("p1").doesNotContain("p2").doesNotContain("abc")
				.contains("\"user\":\"ana\"").contains("\"token\":\"********\"");
	}

	/**
	 * Masks the sensitive query parameters of the logged URL.
	 */
	@Test
	void masksSensitiveQueryParametersInTheLoggedUrl() {
		ch.qos.logback.classic.Logger logger =
				(ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(ReqResService.class);
		ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
				new ch.qos.logback.core.read.ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		try {
			String[] hide = {"token", "API_KEY", null};
			service.printLogReqRes(base().hideParams(hide)
					.query("a=1&Token=abc&api%5Fkey=k2&flag&empty=&x=token=1&bad=%zz").build());
			service.printLogReqRes(base().hideParams(null).query("token=visible").build());
			service.printLogReqRes(base().hideParams(hide).query("").build());
			service.printLogReqRes(base().hideParams(new String[0]).query("token=visible2").build());
		} finally {
			logger.detachAppender(appender);
		}

		java.util.List<String> logs = appender.list.stream().map(ILoggingEvent::getFormattedMessage)
				.filter(message -> message.startsWith("REQUEST")).toList();
		assertThat(logs.get(0)).contains("/orders?a=1&Token=********&api%5Fkey=********&flag&empty=&x=token=1&bad=%zz")
				.doesNotContain("abc").doesNotContain("k2");
		assertThat(logs.get(1)).contains("token=visible");
		assertThat(logs.get(2)).contains("Url: /orders |");
		assertThat(logs.get(3)).contains("token=visible2");
	}

	/**
	 * Masks the fields that are only for the request or only for the response on their side.
	 */
	@Test
	void masksRequestOnlyAndResponseOnlyFieldsOnTheirOwnSide() {
		ch.qos.logback.classic.Logger logger =
				(ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(ReqResService.class);
		ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
				new ch.qos.logback.core.read.ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		try {
			new ReqResService(new JsonDataMasker()).printLogReqRes(base()
					.requestBody("{\"otp\":\"111\",\"token\":\"req-token\"}")
					.responseBody("{\"otp\":\"222\",\"token\":\"res-token\"}")
					.hideRequestFields(new String[] {"otp"})
					.hideResponseFields(new String[] {"token"}).build());
		} finally {
			logger.detachAppender(appender);
		}

		java.util.List<String> logs = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
		String request = logs.stream().filter(message -> message.startsWith("REQUEST")).findFirst().orElseThrow();
		String response = logs.stream().filter(message -> message.startsWith("RESPONSE")).findFirst().orElseThrow();
		assertThat(request).doesNotContain("111").contains("req-token");
		assertThat(response).doesNotContain("res-token").contains("222");
	}

	/**
	 * Logs a request with the given path and exclusions, and counts the request lines that were written.
	 */
	private int loggedRequestsFor(String path, String... excludeUrls) {
		ch.qos.logback.classic.Logger logger =
				(ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(ReqResService.class);
		ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
				new ch.qos.logback.core.read.ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		try {
			new ReqResService(new JsonDataMasker()).printLogReqRes(
					base().path(path).excludeUrls(excludeUrls).hideRequestFields(null).hideResponseFields(null).build());
		} finally {
			logger.detachAppender(appender);
		}
		return (int) appender.list.stream().filter(event -> event.getFormattedMessage().startsWith("REQUEST")).count();
	}

	/**
	 * Excludes by path pattern and not by a substring that matches by chance.
	 */
	@Test
	void excludesByPathPatternAndNotByAccidentalSubstring() {
		String[] patterns = {"/v3/api-docs/**", "/actuator/**", "/**/health", "/files/*.png"};

		assertThat(loggedRequestsFor("/v3/api-docs", patterns)).isZero();
		assertThat(loggedRequestsFor("/v3/api-docs/swagger-config", patterns)).isZero();
		assertThat(loggedRequestsFor("/actuator/health/liveness", patterns)).isZero();
		assertThat(loggedRequestsFor("/api/v1/health", patterns)).isZero();
		assertThat(loggedRequestsFor("/files/logo.png", patterns)).isZero();
		assertThat(loggedRequestsFor("/api/docs-service", patterns)).isEqualTo(1);
		assertThat(loggedRequestsFor("/api/health/report", patterns)).isEqualTo(1);
		assertThat(loggedRequestsFor("/files/a/logo.png", patterns)).isEqualTo(1);
	}

	/**
	 * Still accepts a value without a slash as a substring, with a single warning.
	 */
	@Test
	void aValueWithoutSlashIsStillASubstringButWarnsOnce() {
		ch.qos.logback.classic.Logger logger =
				(ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(ReqResService.class);
		ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
				new ch.qos.logback.core.read.ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		ReqResService own = new ReqResService(new JsonDataMasker());
		try {
			own.printLogReqRes(base().path("/api/docs-service").excludeUrls(new String[] {"docs"}).build());
			own.printLogReqRes(base().path("/other").excludeUrls(new String[] {"docs"}).build());
		} finally {
			logger.detachAppender(appender);
		}

		java.util.List<String> logs = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
		assertThat(logs).filteredOn(message -> message.startsWith("REQUEST")).hasSize(1);
		assertThat(logs).filteredOn(message -> message.contains("is a substring")).hasSize(1);
	}

	/**
	 * Uses an invalid pattern as a substring.
	 */
	@Test
	void anInvalidPatternIsUsedAsASubstring() {
		assertThat(loggedRequestsFor("/a/**/b/**/c/{x", "/**/b/**/c/{x")).isZero();
		assertThat(loggedRequestsFor("/a/**/b/**/c/{x", "/**/{x/**")).isEqualTo(1);
	}

	/**
	 * Keeps the headers as they are when none is hidden.
	 */
	@Test
	void keepsHeadersWhenNoneAreHidden() {
		Map<String, String> headers = Map.of("Authorization", "Bearer x");
		ReqResProperties withoutHidden = base().requestHeaders(headers).hideHeaders(null).build();
		ReqResProperties emptyHidden = base().requestHeaders(headers).hideHeaders(new String[0]).build();
		ReqResProperties noHeaders = base().requestHeaders(null).hideHeaders(new String[] {"Authorization"}).build();

		service.printLogReqRes(withoutHidden);
		service.printLogReqRes(emptyHidden);
		service.printLogReqRes(noHeaders);
	}

	/**
	 * Does not propagate the errors raised while logging.
	 */
	@Test
	void errorsWhileLoggingAreSwallowed() {
		String[] fields = {"p"};
		when(masker.hideFields(any(), any())).thenThrow(new IllegalStateException("x"));
		service.printLogReqRes(base().hideFields(fields).build());
		service.printLogReqRes(base().responseHeaders(null).build());
	}
}
