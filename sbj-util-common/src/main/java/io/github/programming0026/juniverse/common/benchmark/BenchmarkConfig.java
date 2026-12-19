package io.github.programming0026.juniverse.common.benchmark;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.core.env.Environment;

@Configuration
@EnableAspectJAutoProxy
@ComponentScan(basePackages = { "io.github.programming0026.juniverse.common.benchmark" })
public class BenchmarkConfig {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(BenchmarkConfig.class);

	/**
	 * Bean BenchmarkService.
	 *
	 * @return The BenchmarkService
	 */
	@Bean
	public BenchmarkService benchmarkService() {
		return new BenchmarkService();
	}

	/**
	 * Bean BenchmarkAspect.
	 *
	 * @param environment The environment
	 * @return The BenchmarkAspect
	 */
	@Bean
	public BenchmarkAspect benchmarkAspect(Environment environment) {
		LOG.info("Enable benchmark");
		return new BenchmarkAspect(benchmarkService(), environment);
	}
}
