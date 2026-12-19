package io.github.programming0026.juniverse.common.benchmark;

import io.github.programming0026.juniverse.common.util.DateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BenchmarkService {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(BenchmarkService.class);

	/**
	 * Prints the metric.
	 *
	 * @param metric the metric
	 */
	public void printMetric(BenchmarkProperties metric) {
		if (metric.includeMemory()) {
			double heapMemory = metric.heapMemoryUsedBytes() / (1024.0 * 1024.0);
			double nonHeapMemory = metric.nonHeapMemoryUsedBytes() / (1024.0 * 1024.0);
			double totalMemory = metric.memoryUsedBytes() / (1024.0 * 1024.0);
			LOG.info("BENCHMARK - {}.{} | Time: {} | Heap: {} MB | Non-Heap: {} MB | Total: {} MB",
					metric.className(),
					metric.methodName(),
					DateUtil.getFormatFromMillis(metric.executionTimeMs()),
					String.format("%.2f", heapMemory),
					String.format("%.2f", nonHeapMemory),
					String.format("%.2f", totalMemory));
		} else {
			LOG.info("BENCHMARK - {}.{} | Time: {}",
					metric.className(),
					metric.methodName(),
					DateUtil.getFormatFromMillis(metric.executionTimeMs()));
		}
	}
}
