package io.github.programming0026.juniverse.common.util;

/**
 * Constants shared by the classes of the library.
 *
 * @author Java Universe
 */
public final class Constants {
	/**
	 * Instantiates a new constants.
	 */
	private Constants() {
	}

	/** The Constant SWAGGER_PATH_DEFAULT. */
	public static final String SWAGGER_PATH_DEFAULT = "/";

	/** The Constant PORT_HTTP. */
	public static final int PORT_HTTP = 80;

	/** The Constant PORT_HTTPS. */
	public static final int PORT_HTTPS= 443;

	/** The Constant TRACE_TX. */
	public static final String TRACE_TX = "TRACE_TX";

	/** The Constant UNKNOWN_IP. */
	public static final String UNKNOWN_IP = "unknown";

	/** The Constant MASK_VALUE. */
	public static final String MASK_VALUE = "*".repeat(8);

	/** The Constant MASK_NUMERIC. */
	public static final String MASK_NUMERIC = "0".repeat(8);

	/** The Constant PATTERN_DATE. */
	public static final String PATTERN_DATE = "yyyy-MM-dd HH:mm:ss";

}
