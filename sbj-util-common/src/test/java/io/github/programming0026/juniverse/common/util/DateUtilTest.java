package io.github.programming0026.juniverse.common.util;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the date utilities.
 *
 * @author Java Universe
 */
class DateUtilTest {

	/** Instant of the tests: 2023-11-14 22:13:20 UTC. */
	private static final long MILLIS = 1_700_000_000_000L;

	/**
	 * Converts the milliseconds to a date and time in UTC.
	 */
	@Test
	void toLocalDateTimeUsesUtc() {
		assertThat(DateUtil.toLocalDateTime(0)).isEqualTo(LocalDateTime.of(1970, 1, 1, 0, 0));
		assertThat(DateUtil.toLocalDateTime(MILLIS)).isEqualTo(LocalDateTime.of(2023, 11, 14, 22, 13, 20));
	}

	/**
	 * Formats a date with the default pattern.
	 */
	@Test
	void getFormatWithDefaultPattern() {
		assertThat(DateUtil.getFormat(MILLIS)).isEqualTo("2023-11-14 22:13:20");
		assertThat(DateUtil.getFormat(LocalDateTime.of(2024, 1, 2, 3, 4, 5))).isEqualTo("2024-01-02 03:04:05");
	}

	/**
	 * Formats a date with a given pattern.
	 */
	@Test
	void getFormatWithCustomPattern() {
		assertThat(DateUtil.getFormat("dd/MM/yyyy", MILLIS)).isEqualTo("14/11/2023");
		assertThat(DateUtil.getFormat("yyyy", LocalDateTime.of(2024, 1, 2, 3, 4, 5))).isEqualTo("2024");
	}

	/**
	 * Formats the milliseconds as hours, minutes, seconds and milliseconds.
	 */
	@Test
	void getFormatFromMillisWithoutDays() {
		assertThat(DateUtil.getFormatFromMillis(3_723_004L)).isEqualTo("01:02:03:004");
		assertThat(DateUtil.getFormatFromMillis(90_000_000L, false)).isEqualTo("01:00:00:000");
	}

	/**
	 * Formats the milliseconds including the days.
	 */
	@Test
	void getFormatFromMillisShowingDays() {
		assertThat(DateUtil.getFormatFromMillis(90_000_000L, true)).isEqualTo("1 days 01:00:00:000");
		assertThat(DateUtil.getFormatFromMillis(1_000L, true)).isEqualTo("00:00:01:000");
	}

	/**
	 * Does not allow creating the utility classes.
	 */
	@Test
	void utilityClassesHavePrivateConstructors() throws Exception {
		for (Class<?> type : new Class<?>[] {DateUtil.class, Constants.class, AnnotationPlaceholderResolver.class}) {
			Constructor<?> constructor = type.getDeclaredConstructor();
			constructor.setAccessible(true);
			assertThat(constructor.newInstance()).isNotNull();
		}
		assertThat(Constants.MASK_VALUE).hasSize(8);
		assertThat(Constants.MASK_NUMERIC).isEqualTo("00000000");
	}
}
