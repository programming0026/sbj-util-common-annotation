package io.github.programming0026.juniverse.common.pattern;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Represents the outcome of an operation that can end in success ({@link Success})
 * with a value of type {@code T}, or in failure ({@link Failure}) with an error of type {@code E}.
 * <p>
 * Being a sealed interface, the compiler guarantees that only those two variants exist,
 * which allows exhaustive {@code switch} with record patterns:
 *
 * <pre>{@code
 * String message = switch (result) {
 *     case Result.Success<User, String>(var user) -> "Hello " + user.name();
 *     case Result.Failure<User, String>(var error) -> "Error: " + error;
 * };
 * }</pre>
 *
 * Neither the value nor the error accepts {@code null}; for "absence of value" use {@link Optional}
 * inside the success, or your own marker type.
 *
 *
 *
 * @param <T> type of the value on success
 * @param <E> type of the error on failure
 * @author Java Universe
 */
public sealed interface Result<T, E> permits Result.Success, Result.Failure {

	/**
	 * Success variant holding the produced value.
	 *
	 *
	 *
	 * @param <T> type of the value
	 * @param <E> type of the error
	 * @param value resulting value, never {@code null}
	 */
	record Success<T, E>(T value) implements Result<T, E> {
		public Success {
			Objects.requireNonNull(value, "The value of Success cannot be null");
		}
	}

	/**
	 * Failure variant holding the produced error.
	 *
	 *
	 *
	 * @param <T> type of the value
	 * @param <E> type of the error
	 * @param error resulting error, never {@code null}
	 */
	record Failure<T, E>(E error) implements Result<T, E> {
		public Failure {
			Objects.requireNonNull(error, "The error in Failure cannot be null");
		}
	}

	/**
	 * Supplier that may throw checked exceptions.
	 *
	 * @param <T> type of the value
	 * @param <X> type of the exception
	 */
	@FunctionalInterface
	interface CheckedSupplier<T, X extends Exception> {
		T get() throws X;
	}

	/**
	 * Creates a successful result with the given value.
	 *
	 *
	 * @param <T> type of the value
	 * @param <E> type of the error
	 * @param value the value
	 * @return a successful result
	 */
	static <T, E> Result<T, E> success(T value) {
		return new Success<>(value);
	}

	/**
	 * Creates a failed result with the given error.
	 *
	 *
	 * @param <T> type of the value
	 * @param <E> type of the error
	 * @param error the error
	 * @return a failed result
	 */
	static <T, E> Result<T, E> failure(E error) {
		return new Failure<>(error);
	}

	/**
	 * Runs the supplier and captures any exception as a {@link Failure}.
	 * Useful for wrapping APIs that throw checked exceptions.
	 *
	 *
	 * @param <T> type of the value
	 * @param <X> type of the exception
	 * @param supplier the code to run
	 * @return a success with the value, or a failure with the exception
	 */
	static <T, X extends Exception> Result<T, Exception> of(CheckedSupplier<? extends T, X> supplier) {
		Objects.requireNonNull(supplier);
		try {
			return success(supplier.get());
		} catch (Exception e) {
			return failure(e);
		}
	}

	/**
	 * Converts an {@link Optional} into a result; if empty, the supplied error is used.
	 *
	 *
	 * @param <T> type of the value
	 * @param <E> type of the error
	 * @param optional the optional to convert
	 * @param errorSupplier gives the error when the optional is empty
	 * @return a success with the value, or a failure with the supplied error
	 */
	static <T, E> Result<T, E> fromOptional(Optional<? extends T> optional,
		Supplier<? extends E> errorSupplier) {
		Objects.requireNonNull(optional);
		Objects.requireNonNull(errorSupplier);
		return optional.<Result<T, E>>map(Result::success)
				.orElseGet(() -> failure(errorSupplier.get()));
	}

	/**
	 * Combines a list of results into a single result holding the list of values.
	 * Returns the first failure found (fail-fast).
	 *
	 *
	 * @param <T> type of the value
	 * @param <E> type of the error
	 * @param results the results to combine
	 * @return a success with all the values, or the first failure
	 */
	static <T, E> Result<List<T>, E> sequence(List<? extends Result<? extends T, ? extends E>> results) {
		Objects.requireNonNull(results);
		List<T> values = new ArrayList<>(results.size());
		for (Result<? extends T, ? extends E> result : results) {
			switch (result) {
				case Success<? extends T, ? extends E>(var value) -> values.add(value);
				case Failure<? extends T, ? extends E>(var error) -> {
					return failure(error);
				}
			}
		}
		return success(List.copyOf(values));
	}

	/**
	 * Indicates whether the result is a success.
	 *
	 *
	 * @return true if it is a success
	 */
	default boolean isSuccess() {
		return this instanceof Success;
	}

	/**
	 * Indicates whether the result is a failure.
	 *
	 *
	 * @return true if it is a failure
	 */
	default boolean isFailure() {
		return this instanceof Failure;
	}

	/**
	 * Transforms the value if it is a success; a failure is propagated unchanged.
	 *
	 *
	 * @param <U> type of the new or the other value
	 * @param mapper the function to apply
	 * @return the transformed result
	 */
	default <U> Result<U, E> map(Function<? super T, ? extends U> mapper) {
		Objects.requireNonNull(mapper);
		return switch (this) {
			case Success<T, E>(var value) -> success(mapper.apply(value));
			case Failure<T, E>(var error) -> failure(error);
		};
	}

	/**
	 * Chains another operation that also returns a {@link Result}.
	 *
	 *
	 * @param <U> type of the new or the other value
	 * @param mapper the function to apply
	 * @return the result of the function, or the failure
	 */
	@SuppressWarnings("unchecked")
	default <U> Result<U, E> flatMap(Function<? super T, ? extends Result<? extends U, E>> mapper) {
		Objects.requireNonNull(mapper);
		return switch (this) {
			// The cast is safe: Result is immutable and U is effectively covariant
			case Success<T, E>(var value) -> (Result<U, E>) Objects.requireNonNull(mapper.apply(value));
			case Failure<T, E>(var error) -> failure(error);
		};
	}

	/**
	 * Transforms the error if it is a failure; a success is propagated unchanged.
	 *
	 *
	 * @param <F> type of the new error
	 * @param mapper the function to apply
	 * @return the result with the transformed error
	 */
	default <F> Result<T, F> mapError(Function<? super E, ? extends F> mapper) {
		Objects.requireNonNull(mapper);
		return switch (this) {
			case Success<T, E>(var value) -> success(value);
			case Failure<T, E>(var error) -> failure(mapper.apply(error));
		};
	}

	/**
	 * Turns a success into a failure if the value does not satisfy the predicate.
	 *
	 *
	 * @param predicate the condition that the value must meet
	 * @param errorMapper builds the error from the value that does not meet the condition
	 * @return this result, or a failure if the value does not meet the condition
	 */
	default Result<T, E> filter(Predicate<? super T> predicate, Function<? super T, ? extends E> errorMapper) {
		Objects.requireNonNull(predicate);
		Objects.requireNonNull(errorMapper);
		return switch (this) {
			case Success<T, E>(var value) when !predicate.test(value) -> failure(errorMapper.apply(value));
			default -> this;
		};
	}

	/**
	 * Combines this result with another; if either fails, returns the first failure.
	 *
	 *
	 * @param <U> type of the new or the other value
	 * @param <R> type of the result
	 * @param other the other result
	 * @param combiner joins the two values
	 * @return the combined result, or the first failure
	 */
	default <U, R> Result<R, E> zip(Result<? extends U, E> other,
		BiFunction<? super T, ? super U, ? extends R> combiner) {
		Objects.requireNonNull(other);
		Objects.requireNonNull(combiner);
		return flatMap(a -> other.map(b -> combiner.apply(a, b)));
	}

	/**
	 * Replaces a failure with a value computed from the error.
	 *
	 *
	 * @param recovery computes the replacement from the error
	 * @return a success with the replacement, or this one
	 */
	default Result<T, E> recover(Function<? super E, ? extends T> recovery) {
		Objects.requireNonNull(recovery);
		return switch (this) {
			case Success<T, E> s -> s;
			case Failure<T, E>(var error) -> success(recovery.apply(error));
		};
	}

	/**
	 * Replaces a failure with another result computed from the error.
	 *
	 *
	 * @param recovery computes the replacement from the error
	 * @return the replacement, or this one
	 */
	@SuppressWarnings("unchecked")
	default Result<T, E> recoverWith(Function<? super E, ? extends Result<? extends T, E>> recovery) {
		Objects.requireNonNull(recovery);
		return switch (this) {
			case Success<T, E> s -> s;
			case Failure<T, E>(var error) -> (Result<T, E>) Objects.requireNonNull(recovery.apply(error));
		};
	}

	/**
	 * Reduces both branches to a single value.
	 *
	 *
	 * @param <R> type of the result
	 * @param onSuccess applied to the value of a success
	 * @param onFailure applied to the error of a failure
	 * @return what the matching function gives
	 */
	default <R> R fold(Function<? super T, ? extends R> onSuccess,
					   Function<? super E, ? extends R> onFailure) {
		Objects.requireNonNull(onSuccess);
		Objects.requireNonNull(onFailure);
		return switch (this) {
			case Success<T, E>(var value) -> onSuccess.apply(value);
			case Failure<T, E>(var error) -> onFailure.apply(error);
		};
	}

	/**
	 * Returns the value, or the default value if it is a failure.
	 *
	 *
	 * @param defaultValue the value used for a failure
	 * @return the value, or the default
	 */
	default T getOrElse(T defaultValue) {
		return fold(Function.identity(), error -> defaultValue);
	}

	/**
	 * Returns the value, or one computed from the error.
	 *
	 *
	 * @param fallback computes the value from the error
	 * @return the value, or the computed one
	 */
	default T getOrElseGet(Function<? super E, ? extends T> fallback) {
		Objects.requireNonNull(fallback);
		return fold(Function.identity(), fallback);
	}

	/**
	 * Returns the value or throws {@link NoSuchElementException}.
	 * If the error is a {@link Throwable}, it is attached as the cause.
	 *
	 *
	 * @return the value
	 */
	default T orElseThrow() {
		return switch (this) {
			case Success<T, E>(var value) -> value;
			case Failure<T, E>(var error) -> {
				var exception = new NoSuchElementException("The result is a Failure: " + error);
				if (error instanceof Throwable cause) {
					exception.initCause(cause);
				}
				throw exception;
			}
		};
	}

	/**
	 * Returns the value or throws the exception built from the error.
	 *
	 *
	 * @param <X> type of the exception
	 * @param exceptionMapper builds the exception from the error
	 * @return the value
	 */
	default <X extends Throwable> T orElseThrow(Function<? super E, ? extends X> exceptionMapper) throws X {
		Objects.requireNonNull(exceptionMapper);
		return switch (this) {
			case Success<T, E>(var value) -> value;
			case Failure<T, E>(var error) -> throw exceptionMapper.apply(error);
		};
	}

	/**
	 * Returns the error, or throws {@link NoSuchElementException} if it is a success.
	 *
	 *
	 * @return the error
	 */
	default E getError() {
		return switch (this) {
			case Success<T, E> s ->
					throw new NoSuchElementException("The result is a Success and has no error");
			case Failure<T, E>(var error) -> error;
		};
	}

	/**
	 * Runs the action if it is a success and returns the same result (useful for logging).
	 *
	 *
	 * @param action the action to run with the value
	 * @return this one
	 */
	default Result<T, E> peek(Consumer<? super T> action) {
		Objects.requireNonNull(action);
		if (this instanceof Success<T, E>(var value)) {
			action.accept(value);
		}
		return this;
	}

	/**
	 * Runs the action if it is a failure and returns the same result.
	 *
	 *
	 * @param action the action to run with the error
	 * @return this one
	 */
	default Result<T, E> peekError(Consumer<? super E> action) {
		Objects.requireNonNull(action);
		if (this instanceof Failure<T, E>(var error)) {
			action.accept(error);
		}
		return this;
	}

	/**
	 * Converts to an {@link Optional}, discarding the error.
	 *
	 *
	 * @return the value in an optional, empty when there is none
	 */
	default Optional<T> toOptional() {
		return fold(Optional::of, error -> Optional.empty());
	}

	/**
	 * Converts to a {@link Stream} of zero or one element.
	 *
	 *
	 * @return a stream with the value, or an empty one
	 */
	default Stream<T> stream() {
		return fold(Stream::of, error -> Stream.empty());
	}
}