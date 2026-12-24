package io.github.programming0026.juniverse.common.util;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Test helper that returns the INFO messages that a class logs while an action runs.
 *
 * @author Java Universe
 */
public final class LogCapture {

	/**
	 * Not meant to be created.
	 */
	private LogCapture() {
	}

	/**
	 * Runs an action and collects what a class logs at INFO level.
	 *
	 * @param source the class whose logger is observed
	 * @param action the action to run
	 * @return the formatted INFO messages, in order
	 */
	public static List<String> infoOf(Class<?> source, Runnable action) {
		return eventsOf(source, action).stream()
				.filter(event -> event.getLevel() == Level.INFO)
				.map(ILoggingEvent::getFormattedMessage)
				.toList();
	}

	/**
	 * Runs an action and collects the events of the logger of a class.
	 */
	private static List<ILoggingEvent> eventsOf(Class<?> source, Runnable action) {
		Logger logger = (Logger) LoggerFactory.getLogger(source);
		ListAppender<ILoggingEvent> appender = new ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		try {
			action.run();
		} finally {
			logger.detachAppender(appender);
		}
		return appender.list;
	}
}
