package io.github.programming0026.juniverse.common.benchmark;

/**
 * The metrics of one execution of a benchmarked method.
 *
 * @param methodName the method name
 * @param className the class name
 * @param executionTimeMs the execution time ms
 * @param startTime the start time
 * @param endTime the end time
 * @param allocatedBytes the bytes that the thread allocated during the execution, or -1 when they were not
 *        measured, because {@code includeMemory} is false or the JVM cannot tell
 * @param includeMemory whether the memory was asked for
 * @author Java Universe
 */
public record BenchmarkProperties(
		String methodName,
		String className,
		long executionTimeMs,
		long startTime,
		long endTime,
		long allocatedBytes,
		boolean includeMemory) {

	/**
	 * Creates a builder.
	 *
	 * @return the builder
	 */
	public static Builder builder() {
		return new Builder();
	}

	/**
	 * Builder of {@link BenchmarkProperties}.
	 */
	public static final class Builder {

		/** The method name. */
		private String methodName;

		/** The class name. */
		private String className;

		/** The execution time ms. */
		private long executionTimeMs;

		/** The start time. */
		private long startTime;

		/** The end time. */
		private long endTime;

		/** The bytes allocated by the thread, -1 when they were not measured. */
		private long allocatedBytes = -1;

		/** The include memory. */
		private boolean includeMemory;

		private Builder() {
		}

		/**
		 * Sets the method name.
		 *
		 * @param methodName the method name
		 * @return this builder
		 */
		public Builder methodName(String methodName) {
			this.methodName = methodName;
			return this;
		}

		/**
		 * Sets the class name.
		 *
		 * @param className the class name
		 * @return this builder
		 */
		public Builder className(String className) {
			this.className = className;
			return this;
		}

		/**
		 * Sets the execution time ms.
		 *
		 * @param executionTimeMs the execution time ms
		 * @return this builder
		 */
		public Builder executionTimeMs(long executionTimeMs) {
			this.executionTimeMs = executionTimeMs;
			return this;
		}

		/**
		 * Sets the start time.
		 *
		 * @param startTime the start time
		 * @return this builder
		 */
		public Builder startTime(long startTime) {
			this.startTime = startTime;
			return this;
		}

		/**
		 * Sets the end time.
		 *
		 * @param endTime the end time
		 * @return this builder
		 */
		public Builder endTime(long endTime) {
			this.endTime = endTime;
			return this;
		}

		/**
		 * Sets the bytes allocated by the thread.
		 *
		 * @param allocatedBytes the bytes, or -1 when they were not measured
		 * @return this builder
		 */
		public Builder allocatedBytes(long allocatedBytes) {
			this.allocatedBytes = allocatedBytes;
			return this;
		}

		/**
		 * Sets the include memory.
		 *
		 * @param includeMemory the include memory
		 * @return this builder
		 */
		public Builder includeMemory(boolean includeMemory) {
			this.includeMemory = includeMemory;
			return this;
		}

		/**
		 * Builds the Benchmark properties.
		 *
		 * @return the Benchmark properties
		 */
		public BenchmarkProperties build() {
			return new BenchmarkProperties(
				methodName,
				className,
				executionTimeMs,
				startTime,
				endTime,
				allocatedBytes,
				includeMemory);
		}
	}
}
