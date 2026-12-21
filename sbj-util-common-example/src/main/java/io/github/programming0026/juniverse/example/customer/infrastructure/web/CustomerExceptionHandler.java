package io.github.programming0026.juniverse.example.customer.infrastructure.web;

import io.github.programming0026.juniverse.common.exception.GlobalExceptionHandler;
import io.github.programming0026.juniverse.common.exception.ServiceException;
import io.github.programming0026.juniverse.example.customer.domain.CustomerNotFoundException;
import io.github.programming0026.juniverse.example.customer.domain.EmailAlreadyUsedException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Decides which HTTP status each domain exception gets. The domain does not know about HTTP, so the web layer
 * translates, and hands the result to the handler of the library, so the error keeps the same JSON as every
 * other error (with {@code trace} and {@code timestamp}).
 *
 * <p>It has the highest precedence: the handler of the library also catches any {@code Exception}, and it
 * must not get these ones first.
 *
 * @author Java Universe
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CustomerExceptionHandler {

    private final GlobalExceptionHandler libraryHandler;

    /**
     * Creates the handler.
     *
     * @param libraryHandler the handler of the library, used to write the error body
     */
    public CustomerExceptionHandler(GlobalExceptionHandler libraryHandler) {
        this.libraryHandler = libraryHandler;
    }

    /**
     * Answers a missing customer with a 404.
     *
     * @param ex the exception
     * @param request the current request
     * @return the error, in the format of the library
     */
    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<ProblemDetail> notFound(CustomerNotFoundException ex, HttpServletRequest request) {
        return libraryHandler.handleServiceException(new ServiceException(HttpStatus.NOT_FOUND, ex.getMessage()),
                request);
    }

    /**
     * Answers a repeated email with a 409.
     *
     * @param ex the exception
     * @param request the current request
     * @return the error, in the format of the library
     */
    @ExceptionHandler(EmailAlreadyUsedException.class)
    public ResponseEntity<ProblemDetail> conflict(EmailAlreadyUsedException ex, HttpServletRequest request) {
        return libraryHandler.handleServiceException(new ServiceException(HttpStatus.CONFLICT, ex.getMessage()),
                request);
    }
}
