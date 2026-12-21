package io.github.programming0026.juniverse.common.trace;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the decorator that carries the MDC to the threads of an executor.
 *
 * @author Java Universe
 */
class MdcTaskDecoratorTest {

	/** The decorator under test. */
	private final MdcTaskDecorator decorator = new MdcTaskDecorator();

	/**
	 * Leaves the MDC of the test thread empty.
	 */
	@AfterEach
	void clean() {
		MDC.clear();
	}

	/**
	 * Runs the task with the MDC of the thread that submitted it.
	 */
	@Test
	void theTaskSeesTheMdcOfTheSubmitter() throws Exception {
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			MDC.put("TRACE_TX", "from-submitter");

			String withoutDecorator = executor.submit(() -> MDC.get("TRACE_TX")).get();
			String withDecorator = capture(executor);

			assertThat(withoutDecorator).isNull();
			assertThat(withDecorator).isEqualTo("from-submitter");
		} finally {
			executor.shutdownNow();
		}
	}

	/**
	 * Gives back to the worker thread the MDC that it had, since the threads of a pool are reused.
	 */
	@Test
	void theWorkerThreadKeepsItsOwnMdcAfterTheTask() throws Exception {
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			executor.submit(() -> MDC.put("WORKER", "mine")).get();
			MDC.put("TRACE_TX", "from-submitter");

			executor.submit(decorator.decorate(() -> { })).get();

			assertThat(executor.submit(() -> MDC.get("WORKER")).get()).isEqualTo("mine");
			assertThat(executor.submit(() -> MDC.get("TRACE_TX")).get()).isNull();
		} finally {
			executor.shutdownNow();
		}
	}

	/**
	 * Runs the task with an empty MDC when the submitter has none, and restores the worker one afterwards.
	 */
	@Test
	void aSubmitterWithoutMdcGivesAnEmptyOne() throws Exception {
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			executor.submit(() -> MDC.put("WORKER", "mine")).get();

			String[] seen = new String[1];
			executor.submit(decorator.decorate(() -> seen[0] = MDC.get("WORKER"))).get();

			assertThat(seen[0]).isNull();
			assertThat(executor.submit(() -> MDC.get("WORKER")).get()).isEqualTo("mine");
		} finally {
			executor.shutdownNow();
		}
	}

	/**
	 * Gives a new trace id to a task whose submitter has none, as a scheduled method has.
	 */
	@Test
	void aSubmitterWithoutTraceIdGivesTheTaskANewOne() throws Exception {
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			String seen = capture(executor);

			assertThat(seen).isNotBlank();
			assertThat(executor.submit(() -> MDC.get("TRACE_TX")).get()).isNull();
		} finally {
			executor.shutdownNow();
		}
	}

	/**
	 * Makes the trace id when the task runs, so a task that repeats gets a different one each time.
	 */
	@Test
	void aTaskThatRepeatsGetsADifferentTraceIdEachTime() throws Exception {
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			String[] seen = new String[2];
			Runnable task = decorator.decorate(() -> {
				String id = MDC.get("TRACE_TX");
				if (seen[0] == null) {
					seen[0] = id;
				} else {
					seen[1] = id;
				}
			});
			executor.submit(task).get();
			executor.submit(task).get();

			assertThat(seen[0]).isNotBlank();
			assertThat(seen[1]).isNotBlank().isNotEqualTo(seen[0]);
		} finally {
			executor.shutdownNow();
		}
	}

	/**
	 * Gives back the value that a decorated task sees in the MDC.
	 */
	private String capture(ExecutorService executor) throws Exception {
		String[] seen = new String[1];
		executor.submit(decorator.decorate(() -> seen[0] = MDC.get("TRACE_TX"))).get();
		return seen[0];
	}
}
