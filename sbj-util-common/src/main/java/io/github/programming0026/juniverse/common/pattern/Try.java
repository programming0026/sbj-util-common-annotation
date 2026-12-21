package io.github.programming0026.juniverse.common.pattern;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Represents the outcome of an operation that can end in success ({@link Success})
 * or failure ({@link Failure}), inspired by {@code io.vavr.control.Try}.
 *
 * <pre>{@code
 * int number = Try.of(() -> Integer.parseInt("abc"))
 *         .onSuccess(num -> System.out.println("Number: " + num))
 *         .onFailure(error -> System.err.println("Error: " + error.getMessage()))
 *         .getOrElse(0);
 * }</pre>
 *
 *
 *
 * @param <T> type of the value on success
 * @author Java Universe
 */
public sealed interface Try<T> permits Try.Success, Try.Failure {

	/**
	 * Supplier that may throw checked exceptions (IOException, SQLException, etc.).
	 *
	 * @param <T> type of the value
	 * @param <X> type of the exception
	 */
	@FunctionalInterface
	interface CheckedSupplier<T, X extends Exception> {
		T get() throws X;
	}

	/**
	 * Function that may throw checked exceptions.
	 *
	 * @param <T> type of the value
	 * @param <R> type of the result
	 * @param <X> type of the exception
	 */
	@FunctionalInterface
	interface CheckedFunction<T, R, X extends Exception> {
		R apply(T value) throws X;
	}

	/**
	 * Runs the supplier and captures any exception in a {@link Failure}.
	 *
	 *
	 * @param <T> type of the value
	 * @param <X> type of the exception
	 * @param supplier the code to run
	 * @return a success with the value, or a failure with the exception
	 */
	static <T, X extends Exception> Try<T> of(CheckedSupplier<? extends T, X> supplier) {
		Objects.requireNonNull(supplier, "The supplier cannot be null");
		try {
			return new Success<>(supplier.get());
		} catch (Exception e) {
			return new Failure<>(e);
		}
	}

	/**
	 * Creates a successful Try with the given value.
	 *
	 *
	 * @param <T> type of the value
	 * @param value the value
	 * @return a successful result
	 */
	static <T> Try<T> success(T value) {
		return new Success<>(value);
	}

	/**
	 * Creates a failed Try with the given exception.
	 *
	 *
	 * @param <T> type of the value
	 * @param exception the exception
	 * @return a failed result
	 */
	static <T> Try<T> failure(Exception exception) {
		return new Failure<>(exception);
	}

	boolean isSuccess();

	default boolean isFailure() {
		return !isSuccess();
	}

	/**
	 * Returns the value if successful; if it failed, throws the wrapped exception.
	 *
	 *
	 * @return the value
	 */
	T get();

	/**
	 * Returns the exception if it failed; if it succeeded, throws {@link UnsupportedOperationException}.
	 *
	 *
	 * @return the exception
	 */
	Exception getCause();

	/**
	 * Runs the action only if the Try is successful. Returns the same Try for chaining.
	 *
	 *
	 * @param action the action to run with the value
	 * @return this one
	 */
	default Try<T> onSuccess(Consumer<? super T> action) {
		if (this instanceof Success<T>(var value)) {
			action.accept(value);
		}
		return this;
	}

	/**
	 * Runs the action only if the Try failed. Returns the same Try for chaining.
	 *
	 *
	 * @param action the action to run with the exception
	 * @return this one
	 */
	default Try<T> onFailure(Consumer<? super Exception> action) {
		if (this instanceof Failure<T>(var exception)) {
			action.accept(exception);
		}
		return this;
	}

	/**
	 * Transforms the value if successful; if the function throws, the result is a Failure.
	 *
	 *
	 * @param <R> type of the result
	 * @param <X> type of the exception
	 * @param mapper the function to apply
	 * @return the transformed result
	 */
	default <R, X extends Exception> Try<R> map(CheckedFunction<? super T, ? extends R, X> mapper) {
		return switch (this) {
			case Success<T>(var value) -> Try.of(() -> mapper.apply(value));
			case Failure<T>(var exception) -> new Failure<>(exception);
		};
	}

	/**
	 * Chains another operation that also returns a Try.
	 *
	 *
	 * @param <R> type of the result
	 * @param <X> type of the exception
	 * @param mapper the function to apply
	 * @return the result of the function, or the failure
	 */
	default <R, X extends Exception> Try<R> flatMap(CheckedFunction<? super T, Try<R>, X> mapper) {
		return switch (this) {
			case Success<T>(var value) -> {
				try {
					yield Objects.requireNonNull(mapper.apply(value));
				} catch (Exception e) {
					yield new Failure<>(e);
				}
			}
			case Failure<T>(var exception) -> new Failure<>(exception);
		};
	}

	/**
	 * Converts a Failure into a Success using the recovery function.
	 *
	 *
	 * @param <X> type of the exception
	 * @param recovery computes the replacement from the error
	 * @return a success with the replacement, or this one
	 */
	default <X extends Exception> Try<T> recover(CheckedFunction<? super Exception, ? extends T, X> recovery) {
		return switch (this) {
			case Success<T> s -> s;
			case Failure<T>(var exception) -> Try.of(() -> recovery.apply(exception));
		};
	}

	/**
	 * Returns the value if successful; otherwise, the default value.
	 *
	 *
	 * @param other the value used for a failure
	 * @return the value, or the default
	 */
	default T getOrElse(T other) {
		return isSuccess() ? get() : other;
	}

	/**
	 * Same as {@link #getOrElse(Object)} but the default value is computed lazily.
	 *
	 *
	 * @param other computes the value from the exception
	 * @return the value, or the computed one
	 */
	default T getOrElseGet(Function<? super Exception, ? extends T> other) {
		return isSuccess() ? get() : other.apply(getCause());
	}

	/**
	 * Returns the value or throws the exception built from the original cause.
	 *
	 *
	 * @param <X> type of the exception
	 * @param exceptionMapper builds the exception from the cause
	 * @return the value
	 */
	default <X extends Exception> T getOrElseThrow(Function<? super Exception, X> exceptionMapper) throws X {
		if (isSuccess()) {
			return get();
		}
		throw exceptionMapper.apply(getCause());
	}

	/**
	 * Converts the Try into an Optional (empty if it failed or the value is null).
	 *
	 *
	 * @return the value in an optional, empty when there is none
	 */
	default Optional<T> toOptional() {
		return isSuccess() ? Optional.ofNullable(get()) : Optional.empty();
	}

	/**
	 * Successful result.
	 *
	 *
	 * @param <T> type of the value
	 * @param value the value
	 */
	record Success<T>(T value) implements Try<T> {
		@Override
		public boolean isSuccess() {
			return true;
		}

		@Override
		public T get() {
			return value;
		}

		@Override
		public Exception getCause() {
			throw new UnsupportedOperationException("A Success has no cause");
		}
	}

	/**
	 * Failed result.
	 *
	 *
	 * @param <T> type of the value
	 * @param exception the exception
	 */
	record Failure<T>(Exception exception) implements Try<T> {
		public Failure {
			Objects.requireNonNull(exception, "The exception in Failure cannot be null");
		}

		@Override
		public boolean isSuccess() {
			return false;
		}

		@Override
		public T get() {
			if (exception instanceof RuntimeException re) {
				throw re;
			}
			throw new NoSuchElementException("The Try failed: " + exception.getMessage());
		}

		@Override
		public Exception getCause() {
			return exception;
		}
	}
}

