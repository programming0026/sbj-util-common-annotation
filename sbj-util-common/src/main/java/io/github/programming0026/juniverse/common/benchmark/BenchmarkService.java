package io.github.programming0026.juniverse.common.benchmark;

import io.github.programming0026.juniverse.common.util.DateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class BenchmarkService {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(BenchmarkService.class);

	/** The listeners that also receive each metric. */
	private final List<BenchmarkListener> listeners;

	/**
	 * Instantiates a service that only writes the log.
	 */
	public BenchmarkService() {
		this(List.of());
	}

	/**
	 * Instantiates a service that writes the log and also tells the listeners.
	 *
	 * @param listeners the listeners
	 */
	public BenchmarkService(List<BenchmarkListener> listeners) {
		this.listeners = List.copyOf(listeners);
	}

	/**
	 * Prints the metric in the log and passes it to the listeners. A listener that fails is logged and does not
	 * stop the others, nor the method that was measured.
	 *
	 * @param metric the metric
	 */
	public void printMetric(BenchmarkProperties metric) {
		log(metric);
		for (BenchmarkListener listener : listeners) {
			try {
				listener.onMeasured(metric);
			} catch (RuntimeException ex) {
				LOG.warn("A benchmark listener failed: {}", ex.toString());
			}
		}
	}

	/**
	 * Writes the metric in the log.
	 *
	 * @param metric the metric
	 */
	private void log(BenchmarkProperties metric) {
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
