package io.github.programming0026.juniverse.common.trace;

import io.github.programming0026.juniverse.common.autoconfigure.EnableTrace;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.ImportAware;
import org.springframework.core.Ordered;
import org.springframework.core.task.TaskDecorator;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotationMetadata;
import io.github.programming0026.juniverse.common.util.AnnotationPlaceholderResolver;

@Configuration
@ComponentScan(basePackages = { "io.github.programming0026.juniverse.common.trace" })
public class TraceConfig implements ImportAware, EnvironmentAware {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(TraceConfig.class);

	/**
	 * The attributes.
	 */
	private AnnotationAttributes attributes;

	/** The environment used to resolve placeholders. */
	private Environment environment;


	/**
	 * The bean TraceFilter.
	 *
	 * @return The object TraceFilter
	 */
	@Bean
	TraceFilter traceFilter() {
		LOG.info("Enable trace");
		return new TraceFilter(attributes.getString("traceName"));
	}


	/**
	 * The task decorator that carries the trace id to the threads of the executors, such as the one of
	 * {@code @Async}. Spring Boot joins it with the other decorators that the application has.
	 *
	 * @return the decorator
	 */
	@Bean
	TaskDecorator mdcTaskDecorator() {
		return new MdcTaskDecorator();
	}

	/**
	 * The Trace Filter bean.
	 *
	 * @return The FilterRegistrationBean
	 */
	@Bean
	FilterRegistrationBean<TraceFilter> traceFilterBean() {
		FilterRegistrationBean<TraceFilter> bean = new FilterRegistrationBean<>();
		bean.setFilter(traceFilter());
		bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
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
				importMetadata.getAnnotationAttributes(EnableTrace.class.getName(), false));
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
