package io.github.programming0026.juniverse.common.jackson;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.programming0026.juniverse.common.autoconfigure.EnableJackson;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.ImportAware;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotationMetadata;
import io.github.programming0026.juniverse.common.util.AnnotationPlaceholderResolver;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.TimeZone;


/**
 * The Class JacksonConfig.
 *
 * @author Java Universe
 */
@Configuration
@ComponentScan(basePackages = {"io.github.programming0026.juniverse.common.jackson"})
public class JacksonConfig implements ImportAware, EnvironmentAware {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(JacksonConfig.class);


	/** The attributes. */
	private AnnotationAttributes attributes;

	/** The environment used to resolve placeholders. */
	private Environment environment;

	/**
	 * Object mapper.
	 *
	 * @return the object mapper
	 */
	@Bean("customObjectMapper")
	public ObjectMapper objectMapper() {
		LOG.info("Enable objectMapper");
		JsonMapper.Builder builder = JsonMapper.builder();

		builder.defaultTimeZone(TimeZone.getTimeZone(attributes.getString("timeZone")));

		JsonInclude.Include inclusion = attributes.getEnum("serializationInclusion");
		builder.changeDefaultPropertyInclusion(value -> value.withValueInclusion(inclusion)
				.withContentInclusion(inclusion));

		builder.configure(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS,
				attributes.getBoolean("writeDatesAsTimestamps"));
		builder.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
				attributes.getBoolean("failOnUnknownProperties"));
		builder.configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES,
				attributes.getBoolean("failOnNullForPrimitives"));
		builder.configure(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT,
				attributes.getBoolean("acceptEmptyStringAsNull"));

		builder.disable(
				DateTimeFeature.READ_DATE_TIMESTAMPS_AS_NANOSECONDS,
				DateTimeFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE);
		builder.disable(
				DeserializationFeature.FAIL_ON_IGNORED_PROPERTIES,
				DeserializationFeature.EAGER_DESERIALIZER_FETCH);

		return builder.build();
	}

	/**
	 * Sets the import metadata.
	 *
	 * @param importMetadata the new import metadata
	 */
	@Override
	public void setImportMetadata(AnnotationMetadata importMetadata) {
		AnnotationAttributes raw = AnnotationAttributes.fromMap(
				importMetadata.getAnnotationAttributes(EnableJackson.class.getName(), false));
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
