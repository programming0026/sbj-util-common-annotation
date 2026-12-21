package io.github.programming0026.juniverse.common.trace;

import io.github.programming0026.juniverse.common.util.Constants;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

import java.util.Map;
import java.util.UUID;

/**
 * Copies the MDC of the thread that submits a task, which carries the trace id, to the thread that runs it.
 * When the submitter has no trace id, as in a {@code @Scheduled} method or a task that nobody started from a
 * request, each run gets a new one, so its logs can still be followed.
 * It is registered as a bean by {@code @EnableTrace}, and Spring Boot applies it to the executor of
 * {@code @Async} and to the scheduler of {@code @Scheduled}. An executor that the application creates by itself
 * needs {@code setTaskDecorator(new MdcTaskDecorator())}.
 *
 * @author Java Universe
 */
public class MdcTaskDecorator implements TaskDecorator {

	/**
	 * Wraps a task so it runs with the MDC of the thread that submitted it, and with a new trace id when that
	 * MDC has none. The id is made when the task runs and not when it is wrapped, so a task that repeats gets a
	 * different one each time. The MDC that the worker thread had is put back when the task ends, because the
	 * threads of a pool are reused.
	 *
	 * @param runnable the task
	 * @return the task that runs with the MDC of the submitter
	 */
	@Override
	public Runnable decorate(Runnable runnable) {
		Map<String, String> submitterContext = MDC.getCopyOfContextMap();
		return () -> {
			Map<String, String> workerContext = MDC.getCopyOfContextMap();
			try {
				apply(submitterContext);
				if (MDC.get(Constants.TRACE_TX) == null) {
					MDC.put(Constants.TRACE_TX, UUID.randomUUID().toString());
				}
				runnable.run();
			} finally {
				apply(workerContext);
			}
		};
	}

	/**
	 * Replaces the MDC of the current thread.
	 *
	 * @param context the new content, null to leave it empty
	 */
	private static void apply(Map<String, String> context) {
		if (context == null) {
			MDC.clear();
		} else {
			MDC.setContextMap(context);
		}
	}
}
