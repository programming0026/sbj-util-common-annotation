package io.github.programming0026.juniverse.common.autoconfigure;
import io.github.programming0026.juniverse.common.reqres.ReqResConfig;
import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.annotation.ElementType;


/**
 * The Interface EnableRequestResponse.
 *
 * @author Java Universe
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(ReqResConfig.class)
public @interface EnableRequestResponse {
	/**
	 * Paths that are not logged. They are Spring path patterns: {@code *} matches inside one segment and
	 * {@code **} matches any number of segments, for example {@code /actuator/**} or {@code /**&#47;health}.
	 * A value without {@code /} or {@code *}, such as {@code docs}, is still accepted and excludes every path that
	 * contains it, but this is deprecated and a warning is logged.
	 *
	 * @return the path patterns
	 */
	String[] excludeUrls() default {
		"/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html", "/actuator/**"
	};

	/**
	 * Names of the JSON fields whose value is masked in the request and response bodies.
	 * The names are compared ignoring case and fields are masked at any depth.
	 *
	 * @return the field names
	 */
	String[] hideFields() default {};

	/**
	 * Names of the JSON fields whose value is masked only in the request body. They are added to
	 * {@link #hideFields()}.
	 *
	 * @return the field names
	 */
	String[] hideRequestFields() default {};

	/**
	 * Names of the JSON fields whose value is masked only in the response body. They are added to
	 * {@link #hideFields()}.
	 *
	 * @return the field names
	 */
	String[] hideResponseFields() default {};

	/**
	 * Names of the request and response headers whose value is masked in the logs.
	 * The names are compared ignoring case. Setting this attribute replaces the default list, to keep it and
	 * add more names use {@link #additionalHideHeaders()}.
	 *
	 * @return the header names
	 */
	String[] hideHeaders() default {
		"Authorization", "Proxy-Authorization", "Cookie", "Set-Cookie", "X-Api-Key",
		"X-Auth-Token", "X-Csrf-Token", "X-Xsrf-Token"
	};

	/**
	 * Names of more headers to mask. They are added to {@link #hideHeaders()}, which keeps its value.
	 *
	 * @return the header names
	 */
	String[] additionalHideHeaders() default {};

	/**
	 * Names of the query parameters whose value is masked in the logged URL.
	 * The names are compared ignoring case. Setting this attribute replaces the default list, to keep it and
	 * add more names use {@link #additionalHideParams()}.
	 *
	 * @return the parameter names
	 */
	String[] hideParams() default {
		"access_token", "token", "password", "api_key", "apikey", "secret",
		"client_secret", "refresh_token", "id_token"
	};

	/**
	 * Names of more query parameters to mask. They are added to {@link #hideParams()}, which keeps its value.
	 *
	 * @return the parameter names
	 */
	String[] additionalHideParams() default {};

	/**
	 * Max body size in bytes for logging.
	 *
	 * Bodies larger than this limit will be truncated in logs.
	 * Default: 1048576 (1MB)
	 * Use -1 for no limit (not recommended for production)
	 *
	 * @return the max body size in bytes
	 */
	int maxBodySize() default 1048576;  // 1MB
}
