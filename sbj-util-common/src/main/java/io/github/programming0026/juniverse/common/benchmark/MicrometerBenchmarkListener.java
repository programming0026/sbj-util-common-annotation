package io.github.programming0026.juniverse.common.benchmark;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Duration;

/**
 * Publishes the time of each benchmarked method as the timer {@value #METRIC_NAME}, and the bytes that its thread
 * allocated as the summary {@value #ALLOCATED_METRIC_NAME}, both tagged with the class and the method. The
 * allocated bytes are only published when they were measured. It is created by {@code @EnableBenchmark} only when
 * Micrometer is in the classpath. The registry is looked up when a metric arrives, so it does not matter in which
 * order the beans start; if there is none, nothing is published.
 *
 * @author Java Universe
 */
public class MicrometerBenchmarkListener implements BenchmarkListener {

	/** Name of the timer. */
	public static final String METRIC_NAME = "sbj.benchmark";

	/** Name of the summary of the allocated bytes. */
	public static final String ALLOCATED_METRIC_NAME = "sbj.benchmark.allocated";

	/** The registry of the application. */
	private final ObjectProvider<MeterRegistry> registry;

	/**
	 * Instantiates the listener.
	 *
	 * @param registry the registry of the application
	 */
	public MicrometerBenchmarkListener(ObjectProvider<MeterRegistry> registry) {
		this.registry = registry;
	}

	/**
	 * Records the time of the execution in the timer of its class and method, and the allocated bytes in the
	 * summary of the same class and method when they were measured.
	 *
	 * @param metric the metrics of the execution
	 */
	@Override
	public void onMeasured(BenchmarkProperties metric) {
		MeterRegistry meters = registry.getIfAvailable();
		if (meters == null) {
			return;
		}
		Timer.builder(METRIC_NAME)
				.description("Time of the methods marked with @Benchmark")
				.tag("class", metric.className())
				.tag("method", metric.methodName())
				.register(meters)
				.record(Duration.ofNanos(metric.endTime() - metric.startTime()));
		if (metric.includeMemory() && metric.allocatedBytes() >= 0) {
			DistributionSummary.builder(ALLOCATED_METRIC_NAME)
					.description("Bytes allocated by the thread in the @Benchmark methods")
					.baseUnit("bytes")
					.tag("class", metric.className())
					.tag("method", metric.methodName())
					.register(meters)
					.record(metric.allocatedBytes());
		}
	}
}
