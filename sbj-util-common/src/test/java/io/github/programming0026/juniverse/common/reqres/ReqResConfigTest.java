package io.github.programming0026.juniverse.common.reqres;

import io.github.programming0026.juniverse.common.autoconfigure.EnableRequestResponse;
import io.github.programming0026.juniverse.common.util.LogCapture;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the configuration of the request and response logging.
 *
 * @author Java Universe
 */
class ReqResConfigTest {

	/**
	 * Configuration whose hidden field comes from a placeholder.
	 */
	@EnableRequestResponse(hideFields = {"${secret.field}"})
	private static class App {
	}

	/**
	 * Builds the beans with the attributes resolved from the annotation.
	 */
	@Test
	void buildsBeansWithResolvedAttributes() {
		ReqResConfig config = new ReqResConfig();
		config.setEnvironment(new MockEnvironment().withProperty("secret.field", "password"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));

		ReqResFilter filter = config.reqResFilter();
		FilterRegistrationBean<ReqResFilter> bean = config.reqResFilterBean();

		assertThat(config.jsonDataMasker()).isNotNull();
		assertThat(config.reqResService()).isNotNull();
		assertThat(filter).isNotNull();
		assertThat(bean.getFilter()).isNotNull();
		filter.shutdown();
		bean.getFilter().shutdown();
	}

	/**
	 * Logs one informational message when the annotation is enabled.
	 */
	@Test
	void logsThatTheAnnotationStarted() {
		ReqResConfig config = new ReqResConfig();
		config.setEnvironment(new MockEnvironment().withProperty("secret.field", "password"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));

		assertThat(LogCapture.infoOf(ReqResConfig.class, () -> config.reqResFilter().shutdown()))
				.containsExactly("Enable request response");
	}
}
