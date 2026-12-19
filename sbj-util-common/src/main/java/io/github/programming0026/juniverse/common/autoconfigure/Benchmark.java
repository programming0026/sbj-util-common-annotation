package io.github.programming0026.juniverse.common.autoconfigure;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Benchmark {
	/**
	 * Include memory usage in the benchmark metrics.
	 *
	 * @return true to include memory metrics, false otherwise
	 */
	boolean includeMemory() default true;

	/**
	 * List of method names to exclude from benchmarking.
	 * Only applicable when annotation is used at class level.
	 *
	 * @return array of method names to exclude
	 */
	String[] excludeMethods() default {};
}
