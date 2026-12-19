package io.github.programming0026.juniverse.common.trace;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

import java.util.Map;

/**
 * Copies the MDC of the thread that submits a task, which carries the trace id, to the thread that runs it.
 * It is registered as a bean by {@code @EnableTrace}, and Spring Boot applies it to the executor of
 * {@code @Async}. An executor that the application creates by itself needs
 * {@code setTaskDecorator(new MdcTaskDecorator())}.
 */
public class MdcTaskDecorator implements TaskDecorator {

	/**
	 * Wraps a task so it runs with the MDC of the thread that submitted it. The MDC that the worker thread had
	 * is put back when the task ends, because the threads of a pool are reused.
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
