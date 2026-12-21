package io.github.programming0026.juniverse.common.benchmark;

import com.sun.management.ThreadMXBean;

import java.lang.management.ManagementFactory;
import java.util.function.LongSupplier;

/**
 * Reads how many bytes the current thread has allocated since it started. The difference between two readings
 * is what the code that ran in between allocated. The count belongs to the thread, so the garbage collector
 * and the other threads do not change it, and it never goes down.
 * It needs the {@code com.sun.management} extension of HotSpot. When the JVM does not have it, or it is turned
 * off, every reading is {@link #UNAVAILABLE}, and nothing else fails.
 *
 * @author Java Universe
 */
public final class AllocatedMemory {

	/** Value that means that the JVM cannot tell how much a thread allocated. */
	public static final long UNAVAILABLE = -1L;

	/** The source of the readings, chosen once. */
	private static final LongSupplier SOURCE = source();

	/**
	 * Not meant to be created.
	 */
	private AllocatedMemory() {
	}

	/**
	 * Bytes allocated by the current thread so far.
	 *
	 * @return the bytes, or {@link #UNAVAILABLE} if the JVM cannot tell
	 */
	public static long ofCurrentThread() {
		return SOURCE.getAsLong();
	}

	/**
	 * Chooses where the readings come from. The class of the extension is only touched here, inside the
	 * {@code try}, so a JVM without it gets the unavailable source and not an error.
	 *
	 * @return the source of the readings
	 */
	private static LongSupplier source() {
		try {
			if (ManagementFactory.getThreadMXBean() instanceof ThreadMXBean threads
					&& threads.isThreadAllocatedMemorySupported()
					&& threads.isThreadAllocatedMemoryEnabled()) {
				return threads::getCurrentThreadAllocatedBytes;
			}
		} catch (LinkageError | RuntimeException ex) {
			// The JVM has no such extension, or it cannot be used: the readings are unavailable
		}
		return () -> UNAVAILABLE;
	}
}
