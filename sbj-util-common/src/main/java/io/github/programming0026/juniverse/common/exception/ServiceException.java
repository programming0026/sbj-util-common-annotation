package io.github.programming0026.juniverse.common.exception;

import org.springframework.http.HttpStatus;

import java.io.Serial;

/**
 * The Class ServiceException.
 *
 * @author Java Universe
 */
public class ServiceException extends RuntimeException {
	/** The Constant serialVersionUID. */
	@Serial
	private static final long serialVersionUID = 1L;

	/** The status code. */
	private final HttpStatus statusCode;

	/**
	 * Instantiates a new service exception.
	 *
	 * @param status the status
	 * @param message the message
	 */
	public ServiceException(HttpStatus status, String message) {
		super(message);
		this.statusCode = status;
	}

	/**
	 * Instantiates a new service exception.
	 *
	 * @param status the status
	 * @param message the message
	 * @param cause the cause
	 */
	public ServiceException(HttpStatus status, String message, Throwable cause) {
		super(message, cause);
		this.statusCode = status;
	}

	/**
	 * Instantiates a new service exception.
	 *
	 * @param status the status
	 * @param cause the cause
	 */
	public ServiceException(HttpStatus status, Throwable cause) {
		super(cause);
		this.statusCode = status;
	}

	/**
	 * Gets the status code.
	 *
	 * @return the status code
	 */
	public HttpStatus getStatusCode() {
		return statusCode;
	}
}
