package io.github.programming0026.juniverse.common.reqres;

import io.github.programming0026.juniverse.common.autoconfigure.EnableRequestResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.ImportAware;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotationMetadata;
import io.github.programming0026.juniverse.common.util.AnnotationPlaceholderResolver;

/**
 * The Class ReqResConfig.
 *
 * @author Java Universe
 */
@Configuration
@ComponentScan(basePackages = { "io.github.programming0026.juniverse.common.reqres" })
public class ReqResConfig implements ImportAware, EnvironmentAware {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(ReqResConfig.class);

	/** The attributes. */
	private AnnotationAttributes attributes;

	/** The environment used to resolve placeholders. */
	private Environment environment;

	/**
	 * The bean JsonDataMasker.
	 *
	 * @return The JsonDataMasker
	 */
	@Bean
	public JsonDataMasker jsonDataMasker() {
		return new JsonDataMasker();
	}

	/**
	 * The bean ReqResService.
	 *
	 * @return The ReqResService
	 */
	@Bean
	public ReqResService reqResService() {
		return new ReqResService(jsonDataMasker());
	}

	/**
	 * The bean ReqResFilter.
	 *
	 * @return The ReqResFilter
	 */
	@Bean
	public ReqResFilter reqResFilter() {
		LOG.info("Enable request response");
		return new ReqResFilter(attributes, reqResService());
	}

	/**
	 * The ReqResFilter bean.
	 *
	 * @return The FilterRegistrationBean
	 */
	@Bean
	public FilterRegistrationBean<ReqResFilter> reqResFilterBean() {
		FilterRegistrationBean<ReqResFilter> bean = new FilterRegistrationBean<>();
		bean.setFilter(reqResFilter());
		return bean;
	}

	/**
	 * Sets the import metadata.
	 *
	 * @param importMetadata the new import metadata
	 */
	@Override
	public void setImportMetadata(AnnotationMetadata importMetadata) {
		AnnotationAttributes raw = AnnotationAttributes.fromMap(
				importMetadata.getAnnotationAttributes(EnableRequestResponse.class.getName(), false));
		this.attributes = AnnotationPlaceholderResolver.resolve(raw, environment::resolveRequiredPlaceholders);
	}

	/**
	 * Sets the environment.
	 *
	 * @param environment the new environment
	 */
	@Override
	public void setEnvironment(Environment environment) {
		this.environment = environment;
	}
}
