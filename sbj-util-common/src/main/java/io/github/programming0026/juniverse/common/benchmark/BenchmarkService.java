package io.github.programming0026.juniverse.common.benchmark;

import io.github.programming0026.juniverse.common.util.DateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;

/**
 * Writes the log line of each benchmarked method and tells the listeners that publish the metric.
 *
 * @author Java Universe
 */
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
			LOG.info("BENCHMARK - {}.{} | Time: {} | Allocated: {} | JVM Heap: {}",
					metric.className(),
					metric.methodName(),
					DateUtil.getFormatFromMillis(metric.executionTimeMs()),
					formatBytes(metric.allocatedBytes()),
					jvmHeap());
		} else {
			LOG.info("BENCHMARK - {}.{} | Time: {}",
					metric.className(),
					metric.methodName(),
					DateUtil.getFormatFromMillis(metric.executionTimeMs()));
		}
	}

	/**
	 * Describes the heap of the whole JVM at this moment: what it uses and the most that it can grow to. Unlike
	 * the allocated bytes, it is shared by every thread and changes with the garbage collector, so it tells how
	 * loaded the JVM is, not what the method did. When the JVM has no limit, the memory that it holds now is used
	 * as the second number.
	 *
	 * @return the text, such as {@code 210.50 MB of 4.00 GB}
	 */
	static String jvmHeap() {
		Runtime runtime = Runtime.getRuntime();
		long used = runtime.totalMemory() - runtime.freeMemory();
		long limit = runtime.maxMemory() == Long.MAX_VALUE ? runtime.totalMemory() : runtime.maxMemory();
		return formatBytes(used) + " of " + formatBytes(limit);
	}

	/**
	 * Writes a number of bytes in the unit that is easiest to read, so a small method does not show as 0.00 MB.
	 *
	 * @param bytes the bytes, or a negative number when they could not be measured
	 * @return the text, such as {@code 512 B}, {@code 1.5 KB}, {@code 2.25 MB} or {@code 4.00 GB}, or {@code n/a}
	 */
	public static String formatBytes(long bytes) {
		if (bytes < 0) {
			return "n/a";
		}
		if (bytes < 1024) {
			return bytes + " B";
		}
		if (bytes < 1024 * 1024) {
			return String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0);
		}
		if (bytes < 1024L * 1024 * 1024) {
			return String.format(Locale.ROOT, "%.2f MB", bytes / (1024.0 * 1024.0));
		}
		return String.format(Locale.ROOT, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
	}
}
