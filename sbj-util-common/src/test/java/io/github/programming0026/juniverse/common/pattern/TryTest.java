package io.github.programming0026.juniverse.common.pattern;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests of {@link Try}, the outcome of an operation that may throw.
 *
 * @author Java Universe
 */
class TryTest {

	/** Checked exception used as the error of the failures. */
	private static final IOException CHECKED = new IOException("disk");

	/** Unchecked exception used as the error of the failures. */
	private static final IllegalStateException UNCHECKED = new IllegalStateException("state");

	/**
	 * Keeps the value of a supplier that works.
	 */
	@Test
	void ofKeepsTheValueOfASupplierThatWorks() {
		Try<Integer> result = Try.of(() -> 42);

		assertThat(result).isEqualTo(new Try.Success<>(42));
		assertThat(result.isSuccess()).isTrue();
		assertThat(result.isFailure()).isFalse();
	}

	/**
	 * Captures a checked exception that the supplier throws.
	 */
	@Test
	void ofCapturesACheckedException() {
		Try<String> result = Try.of(() -> {
			throw CHECKED;
		});

		assertThat(result.isFailure()).isTrue();
		assertThat(result.getCause()).isSameAs(CHECKED);
	}

	/**
	 * Captures an unchecked exception that the supplier throws.
	 */
	@Test
	void ofCapturesAnUncheckedException() {
		Try<Integer> result = Try.of(() -> Integer.parseInt("abc"));

		assertThat(result.getCause()).isInstanceOf(NumberFormatException.class);
	}

	/**
	 * Rejects a supplier that is null, since there is nothing to run.
	 */
	@Test
	void ofRejectsANullSupplier() {
		assertThatThrownBy(() -> Try.of(null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Accepts a null value in a success, which only {@code toOptional} treats as empty.
	 */
	@Test
	void aSuccessCanHoldANullValue() {
		Try<String> result = Try.success(null);

		assertThat(result.isSuccess()).isTrue();
		assertThat(result.get()).isNull();
		assertThat(result.toOptional()).isEmpty();
	}

	/**
	 * Creates a success and a failure by hand, and refuses a failure without exception.
	 */
	@Test
	void theFactoriesCreateEachVariant() {
		assertThat(Try.success("v")).isEqualTo(new Try.Success<>("v"));
		assertThat(Try.<String>failure(CHECKED)).isEqualTo(new Try.Failure<String>(CHECKED));
		assertThatThrownBy(() -> Try.failure(null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Gives the value of a success.
	 */
	@Test
	void getGivesTheValueOfASuccess() {
		assertThat(Try.success("v").get()).isEqualTo("v");
	}

	/**
	 * Throws again the same unchecked exception of a failure.
	 */
	@Test
	void getThrowsTheUncheckedExceptionOfAFailure() {
		Try<String> failure = Try.failure(UNCHECKED);

		assertThatThrownBy(failure::get).isSameAs(UNCHECKED);
	}

	/**
	 * Throws a {@link NoSuchElementException} with the message of a checked exception, which cannot be thrown
	 * from a method that does not declare it.
	 */
	@Test
	void getWrapsTheCheckedExceptionOfAFailure() {
		Try<String> failure = Try.failure(CHECKED);

		assertThatThrownBy(failure::get).isInstanceOf(NoSuchElementException.class).hasMessageContaining("disk");
	}

	/**
	 * Gives the exception of a failure, and refuses to give one for a success.
	 */
	@Test
	void getCauseExistsOnlyInAFailure() {
		assertThat(Try.failure(CHECKED).getCause()).isSameAs(CHECKED);
		assertThatThrownBy(() -> Try.success(1).getCause()).isInstanceOf(UnsupportedOperationException.class);
	}

	/**
	 * Runs the action of {@code onSuccess} only for a success, and gives back the same object.
	 */
	@Test
	void onSuccessRunsOnlyForASuccess() {
		List<Integer> seen = new ArrayList<>();
		Try<Integer> success = Try.success(7);
		Try<Integer> failure = Try.failure(UNCHECKED);

		assertThat(success.onSuccess(seen::add)).isSameAs(success);
		assertThat(failure.onSuccess(seen::add)).isSameAs(failure);

		assertThat(seen).containsExactly(7);
	}

	/**
	 * Runs the action of {@code onFailure} only for a failure, and gives back the same object.
	 */
	@Test
	void onFailureRunsOnlyForAFailure() {
		List<Exception> seen = new ArrayList<>();
		Try<Integer> success = Try.success(7);
		Try<Integer> failure = Try.failure(UNCHECKED);

		assertThat(success.onFailure(seen::add)).isSameAs(success);
		assertThat(failure.onFailure(seen::add)).isSameAs(failure);

		assertThat(seen).containsExactly(UNCHECKED);
	}

	/**
	 * Transforms the value of a success.
	 */
	@Test
	void mapTransformsTheValue() {
		assertThat(Try.success(3).map(n -> n * 2)).isEqualTo(Try.success(6));
	}

	/**
	 * Turns into a failure when the mapper throws, even a checked exception.
	 */
	@Test
	void mapCapturesWhatTheMapperThrows() {
		Try<Integer> result = Try.success(3).map(n -> {
			throw CHECKED;
		});

		assertThat(result.getCause()).isSameAs(CHECKED);
	}

	/**
	 * Keeps the failure and does not call the mapper.
	 */
	@Test
	void mapKeepsAFailureWithoutCallingTheMapper() {
		List<Integer> calls = new ArrayList<>();

		Try<Integer> result = Try.<Integer>failure(CHECKED).map(n -> {
			calls.add(n);
			return n;
		});

		assertThat(result.getCause()).isSameAs(CHECKED);
		assertThat(calls).isEmpty();
	}

	/**
	 * Chains an operation that gives another {@link Try}.
	 */
	@Test
	void flatMapChainsAnotherTry() {
		assertThat(Try.success(3).flatMap(n -> Try.success(n + 1))).isEqualTo(Try.success(4));
		assertThat(Try.success(3).<Integer, RuntimeException>flatMap(n -> Try.failure(UNCHECKED)).getCause())
				.isSameAs(UNCHECKED);
	}

	/**
	 * Captures what the function of {@code flatMap} throws.
	 */
	@Test
	void flatMapCapturesWhatTheMapperThrows() {
		Try<Integer> result = Try.success(3).flatMap(n -> {
			throw CHECKED;
		});

		assertThat(result.getCause()).isSameAs(CHECKED);
	}

	/**
	 * Turns a null result of the function into a failure, since a {@link Try} cannot be null.
	 */
	@Test
	void flatMapTurnsANullIntoAFailure() {
		Try<Integer> result = Try.success(3).flatMap(n -> null);

		assertThat(result.getCause()).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Keeps the failure and does not call the function of {@code flatMap}.
	 */
	@Test
	void flatMapKeepsAFailure() {
		Try<Integer> result = Try.<Integer>failure(CHECKED).flatMap(n -> Try.success(n + 1));

		assertThat(result.getCause()).isSameAs(CHECKED);
	}

	/**
	 * Turns a failure into a success with the recovery function.
	 */
	@Test
	void recoverTurnsAFailureIntoASuccess() {
		Try<Integer> result = Try.<Integer>failure(CHECKED).recover(error -> error.getMessage().length());

		assertThat(result).isEqualTo(Try.success(4));
	}

	/**
	 * Gives back the same success without calling the recovery.
	 */
	@Test
	void recoverKeepsASuccess() {
		Try<Integer> success = Try.success(1);

		assertThat(success.recover(error -> 0)).isSameAs(success);
	}

	/**
	 * Gives a failure when the recovery throws.
	 */
	@Test
	void recoverCapturesWhatTheRecoveryThrows() {
		Try<Integer> result = Try.<Integer>failure(CHECKED).recover(error -> {
			throw UNCHECKED;
		});

		assertThat(result.getCause()).isSameAs(UNCHECKED);
	}

	/**
	 * Gives the value of a success, or the default of a failure.
	 */
	@Test
	void getOrElseGivesTheValueOrTheDefault() {
		assertThat(Try.success(5).getOrElse(0)).isEqualTo(5);
		assertThat(Try.<Integer>failure(CHECKED).getOrElse(0)).isZero();
	}

	/**
	 * Computes the default from the exception only when it is needed.
	 */
	@Test
	void getOrElseGetComputesTheDefaultFromTheException() {
		assertThat(Try.success(5).getOrElseGet(error -> -1)).isEqualTo(5);
		assertThat(Try.<Integer>failure(CHECKED).getOrElseGet(error -> error.getMessage().length())).isEqualTo(4);
	}

	/**
	 * Gives the value of a success, or throws the exception that the function builds from the cause.
	 */
	@Test
	void getOrElseThrowBuildsTheException() {
		assertThat(Try.success(5).getOrElseThrow(IllegalArgumentException::new)).isEqualTo(5);
		assertThatThrownBy(() -> Try.<Integer>failure(CHECKED).getOrElseThrow(IllegalArgumentException::new))
				.isInstanceOf(IllegalArgumentException.class).hasCause(CHECKED);
	}

	/**
	 * Converts to an {@link Optional}, empty for a failure.
	 */
	@Test
	void toOptionalIsEmptyForAFailure() {
		assertThat(Try.success("v").toOptional()).contains("v");
		assertThat(Try.<String>failure(CHECKED).toOptional()).isEmpty();
	}
}
