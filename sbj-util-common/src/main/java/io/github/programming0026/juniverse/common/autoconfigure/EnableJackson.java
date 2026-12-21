package io.github.programming0026.juniverse.common.autoconfigure;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.programming0026.juniverse.common.jackson.JacksonConfig;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The Interface EnableJackson.
 *
 * @author Java Universe
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Import(JacksonConfig.class)
public @interface EnableJackson {
	/**
	 * Time zone.
	 *
	 * @return the string
	 */
	String timeZone() default "America/Mexico_City";

	/**
	 * Serialization inclusion.
	 *
	 * @return the json include. include
	 */
	JsonInclude.Include serializationInclusion() default JsonInclude.Include.NON_NULL;

	/**
	 * Write dates as timestamps.
	 *
	 * @return true, if successful
	 */
	boolean writeDatesAsTimestamps() default false;

	/**
	 * Fail on unknown properties.
	 *
	 * @return true, if successful
	 */
	boolean failOnUnknownProperties() default false;

	/**
	 * Fail on null for primitives.
	 *
	 * @return true, if successful
	 */
	boolean failOnNullForPrimitives() default true;

	/**
	 * Accept empty string as null.
	 *
	 * @return true, if successful
	 */
	boolean acceptEmptyStringAsNull() default true;
}
