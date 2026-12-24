package io.github.programming0026.juniverse.common.autoconfigure;

import io.github.programming0026.juniverse.common.swagger.SwaggerConfig;
import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The Interface EnableSwagger.
 *
 * @author Java Universe
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(SwaggerConfig.class)
public @interface EnableSwagger {
	/**
	 * Title.
	 *
	 * @return the string
	 */
	String title () default "Title";

	/**
	 * Version.
	 *
	 * @return the string
	 */
	String version () default "1.0.0";

	/**
	 * Description.
	 *
	 * @return the string
	 */
	String description () default "Description";

	/**
	 * Contact url.
	 *
	 * @return the string
	 */
	String contactUrl () default "https://example.com";

	/**
	 * Contact email.
	 *
	 * @return the string
	 */
	String contactEmail() default "support@example.com";

	/**
	 * Contact name.
	 *
	 * @return the string
	 */
	String contactName() default  "API Support";

	/**
	 * Folder name.
	 *
	 * @return the string
	 */
	String folderName() default "swagger-examples";
}
