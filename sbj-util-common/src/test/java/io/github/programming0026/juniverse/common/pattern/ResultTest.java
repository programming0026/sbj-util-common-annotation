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
 * Tests of {@link Result}, the outcome of an operation with a typed error.
 *
 * @author Java Universe
 */
class ResultTest {

	/**
	 * Creates a success and a failure, and refuses a null in either of them.
	 */
	@Test
	void theFactoriesCreateEachVariantAndRefuseNull() {
		assertThat(Result.<Integer, String>success(1)).isEqualTo(new Result.Success<Integer, String>(1));
		assertThat(Result.<Integer, String>failure("e")).isEqualTo(new Result.Failure<Integer, String>("e"));
		assertThatThrownBy(() -> Result.success(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> Result.failure(null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Tells which variant it is.
	 */
	@Test
	void isSuccessAndIsFailureTellTheVariant() {
		Result<Integer, String> ok = Result.success(1);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(ok.isSuccess()).isTrue();
		assertThat(ok.isFailure()).isFalse();
		assertThat(bad.isSuccess()).isFalse();
		assertThat(bad.isFailure()).isTrue();
	}

	/**
	 * Keeps the value of a supplier that works.
	 */
	@Test
	void ofKeepsTheValueOfASupplierThatWorks() {
		Result<Integer, Exception> result = Result.of(() -> 42);

		assertThat(result).isEqualTo(Result.success(42));
	}

	/**
	 * Captures the checked exception that the supplier throws, as the error.
	 */
	@Test
	void ofCapturesAnException() {
		IOException disk = new IOException("disk");

		Result<String, Exception> result = Result.of(() -> {
			throw disk;
		});

		assertThat(result.getError()).isSameAs(disk);
	}

	/**
	 * Turns a null value of the supplier into a failure with a {@link NullPointerException}, since a success
	 * cannot hold null.
	 */
	@Test
	void ofTurnsANullValueIntoAFailure() {
		Result<String, Exception> result = Result.of(() -> null);

		assertThat(result.isFailure()).isTrue();
		assertThat(result.getError()).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Rejects a supplier that is null.
	 */
	@Test
	void ofRejectsANullSupplier() {
		assertThatThrownBy(() -> Result.of(null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Converts an {@link Optional}, with the supplied error when it is empty.
	 */
	@Test
	void fromOptionalUsesTheErrorWhenItIsEmpty() {
		assertThat(Result.<String, String>fromOptional(Optional.of("v"), () -> "none")).isEqualTo(Result.success("v"));
		assertThat(Result.<String, String>fromOptional(Optional.empty(), () -> "none"))
				.isEqualTo(Result.failure("none"));
		assertThatThrownBy(() -> Result.fromOptional(null, () -> "none")).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> Result.fromOptional(Optional.empty(), null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Joins the values of a list of successes, in the same order, into a list that cannot be changed.
	 */
	@Test
	void sequenceJoinsTheValues() {
		Result<List<Integer>, String> joined = Result.sequence(List.of(Result.success(1), Result.success(2)));

		assertThat(joined.getOrElse(List.of())).containsExactly(1, 2);
		assertThatThrownBy(() -> joined.getOrElse(List.of()).add(3)).isInstanceOf(UnsupportedOperationException.class);
	}

	/**
	 * Stops at the first failure and gives its error.
	 */
	@Test
	void sequenceStopsAtTheFirstFailure() {
		List<Result<Integer, String>> results = List.of(
				Result.success(1), Result.failure("first"), Result.failure("second"));

		assertThat(Result.sequence(results)).isEqualTo(Result.failure("first"));
	}

	/**
	 * Gives an empty list of values for an empty list, and refuses a null list.
	 */
	@Test
	void sequenceOfNothingIsASuccessWithAnEmptyList() {
		assertThat(Result.<Integer, String>sequence(List.of())).isEqualTo(Result.success(List.of()));
		assertThatThrownBy(() -> Result.sequence(null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Transforms the value of a success, and keeps a failure.
	 */
	@Test
	void mapTransformsTheValueAndKeepsTheFailure() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(ok.map(n -> n * 2)).isEqualTo(Result.success(6));
		assertThat(bad.map(n -> n * 2)).isEqualTo(Result.failure("e"));
	}

	/**
	 * Chains an operation that gives another {@link Result}.
	 */
	@Test
	void flatMapChainsAnotherResult() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(ok.flatMap(n -> Result.<Integer, String>success(n + 1))).isEqualTo(Result.success(4));
		assertThat(ok.flatMap(n -> Result.<Integer, String>failure("no"))).isEqualTo(Result.failure("no"));
		assertThat(bad.flatMap(n -> Result.<Integer, String>success(n + 1))).isEqualTo(Result.failure("e"));
	}

	/**
	 * Refuses a function of {@code flatMap} that gives null.
	 */
	@Test
	void flatMapRefusesANullResult() {
		Result<Integer, String> ok = Result.success(3);

		assertThatThrownBy(() -> ok.flatMap(n -> null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Transforms the error of a failure, and keeps a success.
	 */
	@Test
	void mapErrorTransformsTheError() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(bad.mapError(String::length)).isEqualTo(Result.failure(1));
		assertThat(ok.mapError(String::length)).isEqualTo(Result.success(3));
	}

	/**
	 * Keeps the success when the value passes the test, and turns it into a failure when it does not.
	 */
	@Test
	void filterTurnsAValueThatFailsTheTestIntoAFailure() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(ok.filter(n -> n > 1, n -> "small")).isSameAs(ok);
		assertThat(ok.filter(n -> n > 5, n -> "small: " + n)).isEqualTo(Result.failure("small: 3"));
		assertThat(bad.filter(n -> n > 5, n -> "small")).isSameAs(bad);
	}

	/**
	 * Combines two successes, and gives the first failure otherwise.
	 */
	@Test
	void zipCombinesTwoResults() {
		Result<Integer, String> one = Result.success(1);
		Result<Integer, String> two = Result.success(2);
		Result<Integer, String> badA = Result.failure("a");
		Result<Integer, String> badB = Result.failure("b");

		assertThat(one.zip(two, Integer::sum)).isEqualTo(Result.success(3));
		assertThat(badA.zip(badB, Integer::sum)).isEqualTo(Result.failure("a"));
		assertThat(one.zip(badB, Integer::sum)).isEqualTo(Result.failure("b"));
	}

	/**
	 * Replaces a failure with a value, and keeps a success.
	 */
	@Test
	void recoverReplacesAFailureWithAValue() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("error");

		assertThat(bad.recover(String::length)).isEqualTo(Result.success(5));
		assertThat(ok.recover(String::length)).isSameAs(ok);
	}

	/**
	 * Replaces a failure with another result, which can also be a failure, and refuses null.
	 */
	@Test
	void recoverWithReplacesAFailureWithAnotherResult() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("error");

		assertThat(bad.recoverWith(error -> Result.<Integer, String>success(0))).isEqualTo(Result.success(0));
		assertThat(bad.recoverWith(error -> Result.<Integer, String>failure("again"))).isEqualTo(Result.failure("again"));
		assertThat(ok.recoverWith(error -> Result.<Integer, String>success(0))).isSameAs(ok);
		assertThatThrownBy(() -> bad.recoverWith(error -> null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Reduces each branch to one value.
	 */
	@Test
	void foldReducesBothBranches() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("error");

		String fromSuccess = ok.fold(n -> "value " + n, error -> "error " + error);
		String fromFailure = bad.fold(n -> "value " + n, error -> "error " + error);

		assertThat(fromSuccess).isEqualTo("value 3");
		assertThat(fromFailure).isEqualTo("error error");
	}

	/**
	 * Gives the value, the default or the one computed from the error.
	 */
	@Test
	void getOrElseGivesTheValueOrAFallback() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("error");

		assertThat(ok.getOrElse(0)).isEqualTo(3);
		assertThat(bad.getOrElse(0)).isZero();
		assertThat(ok.getOrElseGet(String::length)).isEqualTo(3);
		assertThat(bad.getOrElseGet(String::length)).isEqualTo(5);
	}

	/**
	 * Gives the value, or throws {@link NoSuchElementException} with the error in the message.
	 */
	@Test
	void orElseThrowGivesTheValueOrThrows() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("boom");

		assertThat(ok.orElseThrow()).isEqualTo(3);
		assertThatThrownBy(bad::orElseThrow).isInstanceOf(NoSuchElementException.class).hasMessageContaining("boom");
	}

	/**
	 * Attaches the error as the cause when the error is itself an exception.
	 */
	@Test
	void orElseThrowAttachesAnExceptionErrorAsTheCause() {
		IllegalStateException cause = new IllegalStateException("state");
		Result<Integer, Exception> bad = Result.failure(cause);

		assertThatThrownBy(bad::orElseThrow).isInstanceOf(NoSuchElementException.class).hasCause(cause);
	}

	/**
	 * Throws the exception that the function builds from the error.
	 */
	@Test
	void orElseThrowWithAMapperBuildsTheException() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("boom");

		assertThat(ok.orElseThrow(IllegalArgumentException::new)).isEqualTo(3);
		assertThatThrownBy(() -> bad.orElseThrow(IllegalArgumentException::new))
				.isInstanceOf(IllegalArgumentException.class).hasMessage("boom");
	}

	/**
	 * Gives the error of a failure, and refuses to give one for a success.
	 */
	@Test
	void getErrorExistsOnlyInAFailure() {
		assertThat(Result.<Integer, String>failure("e").getError()).isEqualTo("e");
		assertThatThrownBy(() -> Result.<Integer, String>success(1).getError())
				.isInstanceOf(NoSuchElementException.class);
	}

	/**
	 * Runs {@code peek} only for a success and {@code peekError} only for a failure, and gives back the same
	 * object.
	 */
	@Test
	void peekAndPeekErrorRunOnlyOnTheirBranch() {
		List<String> seen = new ArrayList<>();
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(ok.peek(n -> seen.add("ok " + n)).peekError(e -> seen.add("error " + e))).isSameAs(ok);
		assertThat(bad.peek(n -> seen.add("ok " + n)).peekError(e -> seen.add("error " + e))).isSameAs(bad);

		assertThat(seen).containsExactly("ok 3", "error e");
	}

	/**
	 * Converts to an {@link Optional} and to a stream, which are empty for a failure.
	 */
	@Test
	void toOptionalAndStreamAreEmptyForAFailure() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(ok.toOptional()).contains(3);
		assertThat(bad.toOptional()).isEmpty();
		assertThat(ok.stream()).containsExactly(3);
		assertThat(bad.stream()).isEmpty();
	}

	/**
	 * Refuses a null function in the operations that need one.
	 */
	@Test
	void theOperationsRefuseANullFunction() {
		Result<Integer, String> ok = Result.success(3);

		assertThatThrownBy(() -> ok.map(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.flatMap(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.mapError(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.filter(null, n -> "e")).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.filter(n -> true, null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.zip(null, Integer::sum)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.zip(ok, null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.recover(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.recoverWith(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.fold(null, e -> 0)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.fold(n -> 0, null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.getOrElseGet(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.orElseThrow(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.peek(null)).isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> ok.peekError(null)).isInstanceOf(NullPointerException.class);
	}

	/**
	 * Covers all the variants with a {@code switch} that has no default, which the sealed interface allows.
	 */
	@Test
	void aSwitchOverTheVariantsIsExhaustive() {
		Result<Integer, String> ok = Result.success(3);
		Result<Integer, String> bad = Result.failure("e");

		assertThat(describe(ok)).isEqualTo("value 3");
		assertThat(describe(bad)).isEqualTo("error e");
	}

	/**
	 * Describes a result with a {@code switch} over its record patterns.
	 */
	private static String describe(Result<Integer, String> result) {
		return switch (result) {
			case Result.Success<Integer, String>(var value) -> "value " + value;
			case Result.Failure<Integer, String>(var error) -> "error " + error;
		};
	}
}
