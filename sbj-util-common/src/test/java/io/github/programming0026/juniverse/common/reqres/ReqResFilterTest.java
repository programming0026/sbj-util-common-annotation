package io.github.programming0026.juniverse.common.reqres;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/**
 * Tests of the filter that captures the requests and responses.
 *
 * @author Java Universe
 */
class ReqResFilterTest {

	/**
	 * Builds the attributes of the annotation with the given maximum body size.
	 */
	private AnnotationAttributes attributes(Integer maxBodySize) {
		AnnotationAttributes attributes = new AnnotationAttributes();
		attributes.put("excludeUrls", new String[] {"docs"});
		attributes.put("hideFields", new String[] {"password"});
		attributes.put("hideRequestFields", new String[] {"otp"});
		attributes.put("additionalHideHeaders", new String[] {"X-Mine", "authorization"});
		attributes.put("additionalHideParams", new String[] {"auth"});
		attributes.put("hideResponseFields", new String[] {"token"});
		attributes.put("hideHeaders", new String[] {"Authorization"});
		attributes.put("hideParams", new String[] {"token"});
		attributes.put("maxBodySize", maxBodySize == null ? 1048576 : maxBodySize);
		return attributes;
	}

	/**
	 * Runs the filter over the request with a response that has the given body, and gives back what it sent to the service.
	 */
	private ReqResProperties run(Integer maxBodySize, MockHttpServletRequest request,
			String responseBody) throws Exception {
		ReqResService service = mock(ReqResService.class);
		ReqResFilter filter = new ReqResFilter(attributes(maxBodySize), service);
		MockHttpServletResponse response = new MockHttpServletResponse();
		FilterChain chain = (req, res) -> {
			req.getInputStream().readAllBytes();
			res.getWriter().write(responseBody);
			((jakarta.servlet.http.HttpServletResponse) res).setHeader("X-Out", "1");
		};

		filter.doFilter(request, response, chain);

		assertThat(response.getContentAsString()).isEqualTo(responseBody);
		ArgumentCaptor<ReqResProperties> captor = ArgumentCaptor.forClass(ReqResProperties.class);
		verify(service, timeout(5000)).printLogReqRes(captor.capture());
		filter.shutdown();
		return captor.getValue();
	}

	/**
	 * Builds a POST request that has the given body, in UTF-8.
	 */
	private MockHttpServletRequest request(String body) {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/orders");
		request.setQueryString("a=1");
		request.setCharacterEncoding("UTF-8");
		request.setContent(body.getBytes(StandardCharsets.UTF_8));
		request.addHeader("X-Test", "yes");
		return request;
	}

	/**
	 * Captures the request and the response and sends them to the logging service.
	 */
	@Test
	void capturesRequestAndResponse() throws Exception {
		MockHttpServletRequest request = request("{\"a\":1}");
		request.addHeader("X-Forwarded-For", "10.0.0.1, 10.0.0.2");

		ReqResProperties data = run(null, request, "done");

		assertThat(data.method()).isEqualTo("POST");
		assertThat(data.path()).isEqualTo("/orders");
		assertThat(data.query()).isEqualTo("a=1");
		assertThat(data.requestBody()).isEqualTo("{\"a\":1}");
		assertThat(data.responseBody()).isEqualTo("done");
		assertThat(data.requestHeaders()).containsEntry("X-Test", "yes");
		assertThat(data.responseHeaders()).containsEntry("X-Out", "1");
		assertThat(data.remoteAddress()).isEqualTo("10.0.0.1");
		assertThat(data.excludeUrls()).containsExactly("docs");
		assertThat(data.hideRequestFields()).containsExactly("password", "otp");
		assertThat(data.hideResponseFields()).containsExactly("password", "token");
		assertThat(data.hideHeaders()).containsExactly("Authorization", "X-Mine");
		assertThat(data.hideParams()).containsExactly("token", "auth");
		assertThat(data.status()).isEqualTo(200);
	}

	/**
	 * Joins the common hidden fields with the specific ones, with no repeated names.
	 */
	@Test
	void joinsTheCommonFieldsWithTheSpecificOnesWithoutRepetitions() throws Exception {
		AnnotationAttributes attributes = attributes(null);
		attributes.put("hideFields", new String[] {"Password", "pin", null});
		attributes.put("hideRequestFields", new String[] {"PASSWORD", "otp"});
		attributes.put("hideResponseFields", new String[] {});
		ReqResService service = mock(ReqResService.class);
		ReqResFilter filter = new ReqResFilter(attributes, service);

		filter.doFilter(request("x"), new MockHttpServletResponse(), (req, res) -> { });

		ArgumentCaptor<ReqResProperties> captor = ArgumentCaptor.forClass(ReqResProperties.class);
		verify(service, timeout(5000)).printLogReqRes(captor.capture());
		filter.shutdown();
		assertThat(captor.getValue().hideRequestFields()).containsExactly("Password", "pin", "otp");
		assertThat(captor.getValue().hideResponseFields()).containsExactly("Password", "pin");
	}

	/**
	 * Runs the filter over a request and a response with the given content types and bytes, and gives back the captured data.
	 */
	private ReqResProperties runWithBytes(String requestType, byte[] requestBytes, String responseType,
			byte[] responseBytes) throws Exception {
		ReqResService service = mock(ReqResService.class);
		ReqResFilter filter = new ReqResFilter(attributes(null), service);
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/orders");
		request.setContentType(requestType);
		request.setContent(requestBytes);
		FilterChain chain = (req, res) -> {
			req.getInputStream().readAllBytes();
			res.setContentType(responseType);
			res.getOutputStream().write(responseBytes);
		};

		filter.doFilter(request, new MockHttpServletResponse(), chain);

		ArgumentCaptor<ReqResProperties> captor = ArgumentCaptor.forClass(ReqResProperties.class);
		verify(service, timeout(5000)).printLogReqRes(captor.capture());
		filter.shutdown();
		return captor.getValue();
	}

	/**
	 * Reads the bodies as UTF-8 when no charset is declared.
	 */
	@Test
	void readsBodiesWithoutCharsetAsUtf8() throws Exception {
		String text = "{\"name\":\"P\u00e9rez \u00f1 \u20ac\"}";

		ReqResProperties data = runWithBytes("application/json", text.getBytes(StandardCharsets.UTF_8),
				"application/json", text.getBytes(StandardCharsets.UTF_8));

		assertThat(data.requestBody()).isEqualTo(text);
		assertThat(data.responseBody()).isEqualTo(text);
	}

	/**
	 * Reads the body with the charset declared in the content type.
	 */
	@Test
	void usesTheCharsetThatTheContentTypeDeclares() throws Exception {
		String text = "P\u00e9rez";

		ReqResProperties data = runWithBytes("text/plain;charset=ISO-8859-1",
				text.getBytes(StandardCharsets.ISO_8859_1), "text/plain;charset=ISO-8859-1",
				text.getBytes(StandardCharsets.ISO_8859_1));

		assertThat(data.requestBody()).isEqualTo(text);
		assertThat(data.responseBody()).isEqualTo(text);
	}

	/**
	 * Falls back to UTF-8 when the declared charset is not known.
	 */
	@Test
	void anUnknownCharsetFallsBackToUtf8() throws Exception {
		String text = "P\u00e9rez";

		ReqResProperties data = runWithBytes("application/json;charset=bogus",
				text.getBytes(StandardCharsets.UTF_8), "application/json", text.getBytes(StandardCharsets.UTF_8));

		assertThat(data.requestBody()).isEqualTo(text);
	}

	/**
	 * Truncates the bodies that are larger than the limit.
	 */
	@Test
	void truncatesLargeBodies() throws Exception {
		ReqResProperties data = run(5, request("0123456789"), "abcdefghij");

		assertThat(data.requestBody()).startsWith("01234").contains("[TRUNCATED: 5 bytes remaining");
		assertThat(data.responseBody()).startsWith("abcde").contains("[TRUNCATED");
	}

	/**
	 * Cuts the body in the last whole character, so a character of several bytes is never split.
	 */
	@Test
	void truncationDoesNotSplitACharacterOfSeveralBytes() throws Exception {
		ReqResProperties twoBytes = run(5, request("ééééé"), "x");
		ReqResProperties fourBytes = run(6, request("\uD800\uDF48\uD800\uDF48\uD800\uDF48"), "x");
		ReqResProperties nothingFits = run(1, request("€€"), "x");

		assertThat(twoBytes.requestBody()).startsWith("éé" + System.lineSeparator())
				.contains("[TRUNCATED: 6 bytes remaining, total size: 10 bytes]");
		assertThat(fourBytes.requestBody()).startsWith("\uD800\uDF48" + System.lineSeparator())
				.contains("[TRUNCATED: 8 bytes remaining, total size: 12 bytes]");
		assertThat(nothingFits.requestBody()).startsWith(System.lineSeparator())
				.contains("[TRUNCATED: 6 bytes remaining, total size: 6 bytes]");
		assertThat(twoBytes.requestBody() + fourBytes.requestBody() + nothingFits.requestBody())
				.doesNotContain("\uFFFD");
	}

	/**
	 * Keeps the whole character when the limit falls exactly at the end of it.
	 */
	@Test
	void truncationKeepsACharacterThatEndsAtTheLimit() throws Exception {
		ReqResProperties data = run(4, request("ééé"), "x");

		assertThat(data.requestBody()).startsWith("éé" + System.lineSeparator())
				.contains("[TRUNCATED: 2 bytes remaining, total size: 6 bytes]");
	}

	/**
	 * Does not truncate the bodies when the limit is disabled.
	 */
	@Test
	void doesNotTruncateWhenLimitIsDisabled() throws Exception {
		ReqResProperties data = run(0, request("0123456789"), "abcdefghij");
		assertThat(data.requestBody()).isEqualTo("0123456789");
	}

	/**
	 * Logs an empty string for a request without body.
	 */
	@Test
	void emptyRequestBodyIsEmptyString() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/ping");
		ReqResProperties data = run(null, request, "x");
		assertThat(data.requestBody()).isEmpty();
	}

	/**
	 * Takes the remote address from the proxy headers when there are any.
	 */
	@Test
	void resolvesIpFromFallbackHeaders() throws Exception {
		MockHttpServletRequest request = request("x");
		request.addHeader("X-Forwarded-For", "unknown");
		request.addHeader("Proxy-Client-IP", "");
		request.addHeader("WL-Proxy-Client-IP", "unknown");
		request.addHeader("HTTP_CLIENT_IP", "unknown");
		request.addHeader("HTTP_X_FORWARDED_FOR", "192.168.0.9");
		assertThat(run(null, request, "x").remoteAddress()).isEqualTo("192.168.0.9");

		MockHttpServletRequest remote = request("x");
		remote.setRemoteAddr("1.2.3.4");
		assertThat(run(null, remote, "x").remoteAddress()).isEqualTo("1.2.3.4");
	}

	/**
	 * Logs the request even when the rest of the chain fails.
	 */
	@Test
	void logsEvenWhenChainFails() {
		ReqResService service = mock(ReqResService.class);
		ReqResFilter filter = new ReqResFilter(attributes(null), service);
		FilterChain chain = (req, res) -> {
			throw new jakarta.servlet.ServletException("boom");
		};

		assertThatThrownBy(() -> filter.doFilter(request("x"), new MockHttpServletResponse(), chain))
				.isInstanceOf(jakarta.servlet.ServletException.class);

		verify(service, timeout(5000)).printLogReqRes(any());
		filter.shutdown();
	}

	/**
	 * Copies the MDC to the thread that writes the log.
	 */
	@Test
	void copiesMdcToLoggingThread() throws Exception {
		ReqResService service = mock(ReqResService.class);
		CountDownLatch latch = new CountDownLatch(1);
		String[] seen = new String[1];
		doAnswer(invocation -> {
			seen[0] = org.slf4j.MDC.get("k");
			latch.countDown();
			return null;
		}).when(service).printLogReqRes(any());
		ReqResFilter filter = new ReqResFilter(attributes(null), service);
		org.slf4j.MDC.put("k", "v");
		try {
			filter.doFilter(request("x"), new MockHttpServletResponse(), (req, res) -> { });
			assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
			assertThat(seen[0]).isEqualTo("v");
		} finally {
			org.slf4j.MDC.clear();
			filter.shutdown();
		}
	}

	/**
	 * Keeps the interrupted flag when the shutdown is interrupted.
	 */
	@Test
	void shutdownHandlesInterruption() {
		ReqResFilter filter = new ReqResFilter(attributes(null), mock(ReqResService.class));
		Thread.currentThread().interrupt();
		filter.shutdown();
		assertThat(Thread.interrupted()).isTrue();
	}

	/**
	 * Builds the properties of a request whose hidden fields have the given name.
	 */
	private static ReqResProperties.Builder propertiesWith(String hiddenField) {
		return ReqResProperties.builder().method("GET").path("/a").status(200)
				.excludeUrls(new String[] {"/docs/**"})
				.hideRequestFields(new String[] {hiddenField})
				.hideResponseFields(new String[] {hiddenField})
				.hideHeaders(new String[] {"Authorization"})
				.hideParams(new String[] {"token"});
	}

	/**
	 * Compares the properties by the content of their arrays.
	 */
	@Test
	void propertiesAreComparedByTheContentOfTheirArrays() {
		ReqResProperties first = propertiesWith("password").build();
		ReqResProperties same = propertiesWith("password").build();
		ReqResProperties different = propertiesWith("pin").build();

		assertThat(first).isEqualTo(first).isEqualTo(same).hasSameHashCodeAs(same).isNotEqualTo(different);
		assertThat(first).isNotEqualTo(null).isNotEqualTo("text");
		assertThat(first).isNotEqualTo(propertiesWith("password").status(500).build());
		assertThat(first).isNotEqualTo(propertiesWith("password").path("/b").build());
		assertThat(first).isNotEqualTo(propertiesWith("password").hideParams(new String[] {"key"}).build());
	}

	/**
	 * Shows the content of the arrays in the text of the properties, but not the headers or the bodies.
	 */
	@Test
	void propertiesToStringShowsTheContentOfTheArraysButNotTheSensitiveData() {
		String text = propertiesWith("password")
				.requestHeaders(Map.of("Authorization", "Bearer secret-request"))
				.requestBody("{\"password\":\"secret-body\"}")
				.responseHeaders(Map.of("Set-Cookie", "secret-cookie"))
				.responseBody("{\"token\":\"secret-response\"}")
				.build().toString();

		assertThat(text).contains("hideRequestFields=[password]", "hideParams=[token]", "excludeUrls=[/docs/**]",
				"method=GET", "status=200");
		assertThat(text).doesNotContain("secret-request", "secret-body", "secret-cookie", "secret-response");
	}

	/**
	 * Exposes the values given to the builder.
	 */
	@Test
	void propertiesBuilderExposesValues() {
		ReqResProperties properties = ReqResProperties.builder().method("GET").requestHeaders(Map.of()).build();
		assertThat(properties.toString()).contains("GET");
	}
}
