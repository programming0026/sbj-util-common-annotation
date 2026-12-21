package io.github.programming0026.juniverse.common.autoconfigure;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class or a method whose execution time and allocated memory are measured and logged.
 *
 * @author Java Universe
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Benchmark {
	/**
	 * Include in the benchmark the memory that the method allocated. It is the number of bytes that the thread
	 * that runs the method allocated during the call: the garbage collector and the other threads do not change
	 * it, but what the method allocates in other threads is not counted.
	 *
	 * @return true to measure the allocated memory, false otherwise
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
