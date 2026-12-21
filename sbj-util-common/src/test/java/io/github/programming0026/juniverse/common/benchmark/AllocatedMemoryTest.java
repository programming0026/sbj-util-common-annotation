package io.github.programming0026.juniverse.common.benchmark;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the reading of the bytes that a thread allocated, and the way that the benchmark writes them.
 *
 * @author Java Universe
 */
class AllocatedMemoryTest {

	/**
	 * Sink for the arrays, so the compiler cannot remove the allocation.
	 */
	private static volatile Object sink;

	/**
	 * Allocates roughly the given number of bytes in the current thread.
	 */
	private static void allocate(int bytes) {
		sink = new byte[bytes];
	}

	/**
	 * Gives a reading that grows when the thread allocates, and never goes down.
	 */
	@Test
	void theReadingGrowsWithTheAllocationsOfTheThread() {
		long before = AllocatedMemory.ofCurrentThread();
		if (before == AllocatedMemory.UNAVAILABLE) {
			return;
		}
		allocate(1_000_000);
		long after = AllocatedMemory.ofCurrentThread();

		assertThat(after - before).isGreaterThanOrEqualTo(1_000_000);
		assertThat(AllocatedMemory.ofCurrentThread()).isGreaterThanOrEqualTo(after);
	}

	/**
	 * Does not count what another thread allocates.
	 */
	@Test
	void theAllocationsOfAnotherThreadAreNotCounted() throws InterruptedException {
		long before = AllocatedMemory.ofCurrentThread();
		if (before == AllocatedMemory.UNAVAILABLE) {
			return;
		}
		Thread other = new Thread(() -> allocate(20_000_000));
		other.start();
		other.join();
		long after = AllocatedMemory.ofCurrentThread();

		assertThat(after - before).isLessThan(5_000_000);
	}

	/**
	 * Writes the bytes in the unit that is easiest to read, and n/a when they were not measured.
	 */
	@Test
	void theBytesAreWrittenInAReadableUnit() {
		assertThat(BenchmarkService.formatBytes(-1)).isEqualTo("n/a");
		assertThat(BenchmarkService.formatBytes(0)).isEqualTo("0 B");
		assertThat(BenchmarkService.formatBytes(512)).isEqualTo("512 B");
		assertThat(BenchmarkService.formatBytes(1536)).isEqualTo("1.5 KB");
		assertThat(BenchmarkService.formatBytes(2_359_296)).isEqualTo("2.25 MB");
	}

	/**
	 * Describes the heap of the JVM as what it uses and the most that it can grow to, in a readable unit.
	 */
	@Test
	void theHeapOfTheJvmIsDescribedAsUsedOfLimit() {
		assertThat(BenchmarkService.jvmHeap()).matches("\\d+(\\.\\d+)? (B|KB|MB|GB) of \\d+(\\.\\d+)? (B|KB|MB|GB)");
	}

	/**
	 * Writes gigabytes for the limit of a big heap.
	 */
	@Test
	void aBigNumberOfBytesIsWrittenInGigabytes() {
		assertThat(BenchmarkService.formatBytes(4L * 1024 * 1024 * 1024)).isEqualTo("4.00 GB");
	}
}
