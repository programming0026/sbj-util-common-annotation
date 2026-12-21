package io.github.programming0026.juniverse.common.autoconfigure;

import io.github.programming0026.juniverse.common.benchmark.BenchmarkConfig;
import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Turns on the benchmark of the methods marked with {@link Benchmark}.
 *
 * @author Java Universe
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(BenchmarkConfig.class)
public @interface EnableBenchmark {

}
