package io.github.programming0026.juniverse.common.autoconfigure;

import io.github.programming0026.juniverse.common.trace.TraceConfig;
import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The Interface EnableRequestResponse.
 *
 * @author Java Universe
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(TraceConfig.class)
public @interface EnableTrace {
	/**
	 * Trace name.
	 *
	 * @return the string
	 */
	String traceName() default "X-Trace-Id";
}
