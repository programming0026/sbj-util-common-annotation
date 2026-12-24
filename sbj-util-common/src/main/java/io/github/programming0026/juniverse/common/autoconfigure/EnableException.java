package io.github.programming0026.juniverse.common.autoconfigure;
import io.github.programming0026.juniverse.common.exception.ExceptionConfig;
import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.annotation.ElementType;

/**
 * The Interface EnableException.
 *
 * @author Java Universe
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(ExceptionConfig.class)
public @interface EnableException {
	/**
	 * Time zone of the timestamp of the errors.
	 *
	 * @return the id of the time zone, {@code UTC} by default
	 */
	String timeZone() default "UTC";

	/**
	 * Whether the timestamp of the errors includes the offset of the time zone.
	 * When true it is written as an {@code OffsetDateTime} (for example {@code 2026-12-18T10:15:30-06:00}),
	 * when false as a {@code LocalDateTime} without offset (for example {@code 2026-12-18T10:15:30}).
	 *
	 * @return true to include the offset, false to write the local date and time only
	 */
	boolean timestampWithOffset() default true;

	/**
	 * Whether each validation error includes the value that was rejected, as {@code rejectedValue}.
	 * It is off by default because the value may be sensitive, such as a password that is too short. When it is
	 * on, the value travels in the response, and {@code hideFields} of {@link EnableRequestResponse} does not
	 * mask it in the log by the name of the original field.
	 *
	 * @return true to include the rejected value, false to leave it out
	 */
	boolean includeRejectedValue() default false;
}
