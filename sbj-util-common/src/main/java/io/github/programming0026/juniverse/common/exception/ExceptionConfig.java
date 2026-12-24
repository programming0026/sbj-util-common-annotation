package io.github.programming0026.juniverse.common.exception;

import io.github.programming0026.juniverse.common.autoconfigure.EnableException;
import io.github.programming0026.juniverse.common.util.AnnotationPlaceholderResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportAware;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotationMetadata;

import java.time.ZoneId;

/**
 * The Class ExceptionConfig.
 *
 * @author Java Universe
 */
@Configuration
public class ExceptionConfig implements ImportAware, EnvironmentAware {

	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(ExceptionConfig.class);

	/** The attributes. */
	private AnnotationAttributes attributes;

	/** The environment used to resolve placeholders. */
	private Environment environment;

	/**
	 * The global exception handler, created with the time zone of the annotation.
	 *
	 * @return the global exception handler
	 */
	@Bean
	public GlobalExceptionHandler globalExceptionHandler() {
		LOG.info("Enable exception");
		return new GlobalExceptionHandler(ZoneId.of(attributes.getString("timeZone")),
				attributes.getBoolean("timestampWithOffset"),
				attributes.getBoolean("includeRejectedValue"));
	}

	/**
	 * Sets the import metadata.
	 *
	 * @param importMetadata the new import metadata
	 */
	@Override
	public void setImportMetadata(AnnotationMetadata importMetadata) {
		AnnotationAttributes raw = AnnotationAttributes.fromMap(
				importMetadata.getAnnotationAttributes(EnableException.class.getName(), false));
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
