package io.github.programming0026.juniverse.common.benchmark;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Duration;

/**
 * Publishes the time of each benchmarked method as the timer {@value #METRIC_NAME}, tagged with the class and the
 * method. It is created by {@code @EnableBenchmark} only when Micrometer is in the classpath. The registry is
 * looked up when a metric arrives, so it does not matter in which order the beans start; if there is none, the
 * metric is not published.
 * The memory of the log line is not published: it is the difference of the memory of the whole JVM before and
 * after the call, so it also counts other threads and garbage collections, and Micrometer already has the
 * {@code jvm.memory.*} metrics.
 */
public class MicrometerBenchmarkListener implements BenchmarkListener {

	/** Name of the timer. */
	public static final String METRIC_NAME = "sbj.benchmark";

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
	 * Records the time of the execution in the timer of its class and method.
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
	}
}
