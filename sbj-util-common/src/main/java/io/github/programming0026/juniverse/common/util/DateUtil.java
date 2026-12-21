package io.github.programming0026.juniverse.common.util;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Date and time helpers.
 *
 * @author Java Universe
 */
public final class DateUtil {
	/**
	 * Instantiates a new date util.
	 */
	private DateUtil() {

	}

	/**
	 * To local date time.
	 *
	 * @param millis the millis
	 * @return the local date time
	 */
	public static LocalDateTime toLocalDateTime(long millis) {
		return Instant.ofEpochMilli(millis)
				.atZone(ZoneOffset.UTC)
				.toLocalDateTime();
	}

	/**
	 * Gets the format.
	 *
	 * @param millis the millis
	 * @return the format
	 */
	public static String getFormat(long millis) {
		return getFormat(Constants.PATTERN_DATE, toLocalDateTime(millis));
	}

	/**
	 * Gets the format.
	 *
	 * @param pattern the pattern
	 * @param millis the millis
	 * @return the format
	 */
	public static String getFormat(String pattern, long millis) {
		return getFormat(pattern, toLocalDateTime(millis));
	}

	/**
	 * Gets the format.
	 *
	 * @param dateTime the date time
	 * @return the format
	 */
	public static String getFormat(LocalDateTime dateTime) {
		return getFormat(Constants.PATTERN_DATE, dateTime);
	}

	/**
	 * Gets the format.
	 *
	 * @param pattern the pattern
	 * @param dateTime the date time
	 * @return the format
	 */
	public static String getFormat(String pattern, LocalDateTime dateTime) {
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
		return dateTime.format(formatter);
	}

	/**
	 * Gets the format from millis.
	 *
	 * @param milliseconds the milliseconds
	 * @return the format from millis
	 */
	public static String getFormatFromMillis(long milliseconds) {
		return getFormatFromMillis(milliseconds, false);
	}

	/**
	 * Gets the format from millis.
	 *
	 * @param milliseconds the milliseconds
	 * @param showDays the show days
	 * @return the format from millis
	 */
	public static String getFormatFromMillis(long milliseconds, boolean showDays) {
		Duration duration = Duration.ofMillis(milliseconds);

		long days = duration.toDaysPart();
		long hours = duration.toHoursPart();
		long minutes = duration.toMinutesPart();
		long seconds = duration.toSecondsPart();
		long millis = duration.toMillisPart();

		if (showDays && days > 0) {
			return String.format("%d days %02d:%02d:%02d:%03d",
					days, hours, minutes, seconds, millis);
		} else {
			return String.format("%02d:%02d:%02d:%03d",
					hours, minutes, seconds, millis);
		}
	}
}
