package io.github.programming0026.juniverse.common.benchmark;

import io.github.programming0026.juniverse.common.autoconfigure.Benchmark;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import io.github.programming0026.juniverse.common.util.LogCapture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.env.MockEnvironment;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests of the benchmark aspect, its service and its configuration.
 */
class BenchmarkTest {

	/**
	 * Class with {@code @Benchmark} that excludes a method named by a placeholder.
	 */
	@Benchmark(excludeMethods = {"${skip}"})
	private static class Annotated {
	}

	/**
	 * Class with {@code @Benchmark} that excludes no method and does not measure the memory.
	 */
	@Benchmark(includeMemory = false)
	private static class NoExclusions {
	}

	/**
	 * Class without the annotation, which must not be measured.
	 */
	private static class Plain {
	}

	/** Mock of the service that receives the metrics. */
	private final BenchmarkService service = mock(BenchmarkService.class);
	/** Environment that gives the value of the placeholder of the annotation. */
	private final MockEnvironment environment = new MockEnvironment().withProperty("skip", "ignored");
	/** The aspect under test. */
	private final BenchmarkAspect aspect = new BenchmarkAspect(service, environment);

	/**
	 * Builds a join point that calls the given method of the target and returns "result".
	 */
	private ProceedingJoinPoint joinPoint(Object target, String method) throws Throwable {
		ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
		Signature signature = mock(Signature.class);
		when(signature.getName()).thenReturn(method);
		when(signature.getDeclaringType()).thenReturn(Annotated.class);
		when(joinPoint.getSignature()).thenReturn(signature);
		when(joinPoint.getTarget()).thenReturn(target);
		when(joinPoint.proceed()).thenReturn("result");
		return joinPoint;
	}

	/**
	 * Measures a method annotated with the benchmark annotation.
	 */
	@Test
	void measuresAnnotatedMethod() throws Throwable {
		Benchmark benchmark = Annotated.class.getAnnotation(Benchmark.class);
		Object result = aspect.measureAnnotatedMethod(joinPoint(new Annotated(), "run"), benchmark);

		assertThat(result).isEqualTo("result");
		verify(service).printMetric(any());
	}

	/**
	 * Measures every method of a class that carries the annotation.
	 */
	@Test
	void measuresClassLevelAnnotation() throws Throwable {
		assertThat(aspect.measureAnnotatedClass(joinPoint(new Annotated(), "run"))).isEqualTo("result");
		assertThat(aspect.measureAnnotatedClass(joinPoint(new NoExclusions(), "run"))).isEqualTo("result");
		verify(service, times(2)).printMetric(any());
	}

	/**
	 * Skips the methods that are excluded by a name coming from a placeholder.
	 */
	@Test
	void skipsMethodsExcludedThroughPlaceholder() throws Throwable {
		assertThat(aspect.measureAnnotatedClass(joinPoint(new Annotated(), "ignored"))).isEqualTo("result");
		verify(service, never()).printMetric(any());
	}

	/**
	 * Does not measure a class that has no annotation.
	 */
	@Test
	void classWithoutAnnotationIsNotMeasured() throws Throwable {
		assertThat(aspect.measureAnnotatedClass(joinPoint(new Plain(), "run"))).isEqualTo("result");
		verify(service, never()).printMetric(any());
	}

	/**
	 * Reports the metrics even when the measured method throws.
	 */
	@Test
	void metricsAreReportedWhenMethodFails() throws Throwable {
		ProceedingJoinPoint joinPoint = joinPoint(new Annotated(), "run");
		when(joinPoint.proceed()).thenThrow(new IllegalStateException("boom"));

		assertThatThrownBy(() -> aspect.measureAnnotatedMethod(joinPoint, Annotated.class.getAnnotation(Benchmark.class)))
				.isInstanceOf(IllegalStateException.class);
		verify(service).printMetric(any());
	}

	/**
	 * Logs the metrics with and without the memory section.
	 */
	@Test
	void serviceLogsWithAndWithoutMemory() {
		BenchmarkService real = new BenchmarkService();
		BenchmarkProperties.Builder builder = BenchmarkProperties.builder()
				.className("C").methodName("m").executionTimeMs(1500)
				.heapMemoryUsedBytes(1024 * 1024).nonHeapMemoryUsedBytes(2048).memoryUsedBytes(4096);

		real.printMetric(builder.includeMemory(true).build());
		real.printMetric(builder.includeMemory(false).build());

		assertThat(builder.build().toString()).contains("className=C");
		assertThat(builder.build().executionTimeMs()).isEqualTo(1500);
	}

	/**
	 * Gives the metric to the listeners, and keeps going when one of them fails.
	 */
	@Test
	void serviceTellsTheListenersAndSurvivesOneThatFails() {
		List<BenchmarkProperties> received = new ArrayList<>();
		BenchmarkListener failing = metric -> {
			throw new IllegalStateException("broken");
		};
		BenchmarkService real = new BenchmarkService(List.of(failing, received::add));
		BenchmarkProperties metric = BenchmarkProperties.builder().className("C").methodName("m").build();

		real.printMetric(metric);

		assertThat(received).containsExactly(metric);
	}

	/**
	 * Gives an empty provider of listeners, as an application without any has.
	 */
	@SuppressWarnings("unchecked")
	private static ObjectProvider<BenchmarkListener> noListeners() {
		ObjectProvider<BenchmarkListener> listeners = mock(ObjectProvider.class);
		when(listeners.orderedStream()).thenReturn(Stream.empty());
		return listeners;
	}

	/**
	 * Creates the beans of the configuration.
	 */
	@Test
	void configCreatesBeans() {
		BenchmarkConfig config = new BenchmarkConfig();
		assertThat(config.benchmarkService(noListeners())).isNotNull();
		assertThat(config.benchmarkAspect(service, environment)).isNotNull();
	}

	/**
	 * Logs one informational message when the annotation is enabled.
	 */
	@Test
	void logsThatTheAnnotationStarted() {
		assertThat(LogCapture.infoOf(BenchmarkConfig.class,
				() -> new BenchmarkConfig().benchmarkAspect(service, environment)))
				.containsExactly("Enable benchmark");
	}
}
