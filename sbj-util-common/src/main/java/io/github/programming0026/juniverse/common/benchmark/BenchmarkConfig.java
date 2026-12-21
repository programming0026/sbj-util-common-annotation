package io.github.programming0026.juniverse.common.benchmark;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.core.env.Environment;

/**
 * Configuration of {@code @EnableBenchmark}: the aspect, the service and, with Micrometer, the metrics.
 *
 * @author Java Universe
 */
@Configuration
@EnableAspectJAutoProxy
@ComponentScan(basePackages = { "io.github.programming0026.juniverse.common.benchmark" })
public class BenchmarkConfig {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(BenchmarkConfig.class);

	/**
	 * Bean BenchmarkService.
	 *
	 * @param listeners the listeners that also receive each metric
	 * @return The BenchmarkService
	 */
	@Bean
	public BenchmarkService benchmarkService(ObjectProvider<BenchmarkListener> listeners) {
		return new BenchmarkService(listeners.orderedStream().toList());
	}

	/**
	 * Bean BenchmarkAspect.
	 *
	 * @param benchmarkService The BenchmarkService
	 * @param environment The environment
	 * @return The BenchmarkAspect
	 */
	@Bean
	public BenchmarkAspect benchmarkAspect(BenchmarkService benchmarkService, Environment environment) {
		LOG.info("Enable benchmark");
		return new BenchmarkAspect(benchmarkService, environment);
	}

	/**
	 * Publishes the times as Micrometer metrics. It is used only when the application has Micrometer.
	 */
	@Configuration(proxyBeanMethods = false)
	@ConditionalOnClass(name = "io.micrometer.core.instrument.MeterRegistry")
	public static class Metrics {

		/**
		 * The listener that records each time in the registry of the application.
		 *
		 * @param registry the registry, which may start later than this bean
		 * @return the listener
		 */
		@Bean
		public BenchmarkListener micrometerBenchmarkListener(
				ObjectProvider<io.micrometer.core.instrument.MeterRegistry> registry) {
			return new MicrometerBenchmarkListener(registry);
		}
	}
}
