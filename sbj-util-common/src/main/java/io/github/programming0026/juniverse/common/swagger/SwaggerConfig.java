package io.github.programming0026.juniverse.common.swagger;

import io.github.programming0026.juniverse.common.autoconfigure.EnableSwagger;
import io.github.programming0026.juniverse.common.util.Constants;
import io.github.programming0026.juniverse.common.exception.GlobalExceptionHandler;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.ImportAware;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.env.Environment;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.core.type.AnnotationMetadata;
import io.github.programming0026.juniverse.common.util.AnnotationPlaceholderResolver;

/**
 * Configuration of {@code @EnableSwagger}: the OpenAPI information and the customiser of the examples.
 *
 * @author Java Universe
 */
public class SwaggerConfig implements ImportAware, EnvironmentAware {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(SwaggerConfig.class);

	/** The attributes. */
	private AnnotationAttributes attributes;

	/** The environment used to resolve placeholders. */
	private Environment environment;

	/**
	 * Customiser that adds the examples found in the configured folder to the OpenAPI document.
	 *
	 * @param request the current request
	 * @param resolver the resolver used to locate the example files
	 * @param exceptionHandler the global exception handler, only present when the exceptions are enabled
	 * @return the customiser
	 */
	@Bean
	public OpenApiCustomiserConfig openApiCustomiser(HttpServletRequest request, ResourcePatternResolver resolver,
			ObjectProvider<GlobalExceptionHandler> exceptionHandler) {
		GlobalExceptionHandler handler = exceptionHandler.getIfAvailable();
		Schema<?> errorSchema = handler == null
				? null
				: ErrorResponseSchema.create(handler.isTimestampWithOffset(),
						handler.isIncludeRejectedValue());
		return new OpenApiCustomiserConfig(request, resolver, attributes, errorSchema);
	}

	/**
	 * Open API.
	 *
	 * @return the open API
	 */
	@Bean
	public OpenAPI openAPI() {
		LOG.info("Enable swagger");
		return new OpenAPI().info(getInfo())
				.addServersItem(new Server().url(Constants.SWAGGER_PATH_DEFAULT));
	}

	/**
	 * Gets the info.
	 *
	 * @return the info
	 */
	@Bean
	public Info getInfo() {
		Info info = new Info();
		info.setTitle(attributes.getString("title"));
		info.setDescription(attributes.getString("description"));
		info.setVersion(attributes.getString("version"));
		info.setContact(getContact());
		return info;
	}

	/**
	 * Gets the contact.
	 *
	 * @return the contact
	 */
	@Bean
	public Contact getContact() {
		return new Contact()
				.name(attributes.getString("contactName"))
				.url(attributes.getString("contactUrl"))
				.email(attributes.getString("contactEmail"));
	}

	/**
	 * Sets the import metadata.
	 *
	 * @param importMetadata the new import metadata
	 */
	@Override
	public void setImportMetadata(AnnotationMetadata importMetadata) {
		AnnotationAttributes raw = AnnotationAttributes.fromMap(
				importMetadata.getAnnotationAttributes(EnableSwagger.class.getName(), false));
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
