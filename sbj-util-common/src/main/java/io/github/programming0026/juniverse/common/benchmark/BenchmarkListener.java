package io.github.programming0026.juniverse.common.benchmark;

/**
 * Receives the metrics of each execution of a benchmarked method, besides the log line. A bean of this type is
 * picked up by {@code @EnableBenchmark}, so an application can send the times to the system that it uses.
 *
 * @author Java Universe
 */
@FunctionalInterface
public interface BenchmarkListener {

	/**
	 * Called after each execution of a benchmarked method, also when the method threw an exception.
	 *
	 * @param metric the metrics of the execution
	 */
	void onMeasured(BenchmarkProperties metric);
}
