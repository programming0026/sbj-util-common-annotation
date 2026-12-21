package io.github.programming0026.juniverse.common.benchmark;

import io.github.programming0026.juniverse.common.autoconfigure.Benchmark;
import io.github.programming0026.juniverse.common.autoconfigure.EnableBenchmark;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests of the publication of the benchmark times as Micrometer metrics, with the beans that
 * {@code @EnableBenchmark} creates.
 *
 * @author Java Universe
 */
@SpringBootTest(classes = MicrometerBenchmarkListenerTest.TestApp.class)
class MicrometerBenchmarkListenerTest {

	/**
	 * Application with the benchmark annotation and its own registry.
	 */
	@SpringBootConfiguration
	@EnableAutoConfiguration
	@EnableBenchmark
	static class TestApp {

		/**
		 * The registry where the times are published.
		 */
		@Bean
		MeterRegistry testRegistry() {
			return new SimpleMeterRegistry();
		}

		/**
		 * The service whose methods are measured.
		 */
		@Bean
		Measured measured() {
			return new Measured();
		}
	}

	/**
	 * Service with a method that is measured and another that fails.
	 */
	@Service
	static class Measured {

		/**
		 * Method that is measured.
		 */
		@Benchmark
		public String work() {
			return "done";
		}

		/**
		 * Method that is measured with the memory turned off.
		 *
		 * @return a text
		 */
		@Benchmark(includeMemory = false)
		public String withoutMemory() {
			return "quiet";
		}

		/**
		 * Method that is measured and throws.
		 */
		@Benchmark
		public void fails() {
			throw new IllegalStateException("boom");
		}
	}

	/** The registry of the application. */
	@Autowired
	private MeterRegistry registry;

	/** The service whose methods are measured. */
	@Autowired
	private Measured measured;

	/**
	 * Records one timer per class and method, with a count for each call.
	 */
	@Test
	void aBenchmarkedMethodIsPublishedAsATimer() {
		measured.work();
		measured.work();

		Timer timer = registry.get(MicrometerBenchmarkListener.METRIC_NAME)
				.tag("class", "Measured").tag("method", "work").timer();
		assertThat(timer.count()).isGreaterThanOrEqualTo(2);
		assertThat(timer.totalTime(TimeUnit.NANOSECONDS)).isPositive();
	}

	/**
	 * Publishes the bytes that the thread allocated, as a summary with the same tags as the timer.
	 */
	@Test
	void theAllocatedBytesArePublishedAsASummary() {
		measured.work();

		DistributionSummary summary = registry.find(MicrometerBenchmarkListener.ALLOCATED_METRIC_NAME)
				.tag("class", "Measured").tag("method", "work").summary();
		if (AllocatedMemory.ofCurrentThread() == AllocatedMemory.UNAVAILABLE) {
			assertThat(summary).isNull();
			return;
		}
		assertThat(summary).isNotNull();
		assertThat(summary.count()).isPositive();
		assertThat(summary.totalAmount()).isNotNegative();
		assertThat(summary.getId().getBaseUnit()).isEqualTo("bytes");
	}

	/**
	 * Publishes the time but not the bytes when the method turns the memory off.
	 */
	@Test
	void noBytesArePublishedWhenTheMemoryIsOff() {
		measured.withoutMemory();

		assertThat(registry.get(MicrometerBenchmarkListener.METRIC_NAME)
				.tag("method", "withoutMemory").timer().count()).isPositive();
		assertThat(registry.find(MicrometerBenchmarkListener.ALLOCATED_METRIC_NAME)
				.tag("method", "withoutMemory").summary()).isNull();
	}

	/**
	 * Does not publish bytes that were not measured, even if the memory was asked for.
	 */
	@Test
	void bytesThatWereNotMeasuredAreNotPublished() {
		registry.getMeters();
		new MicrometerBenchmarkListener(providerOf(registry)).onMeasured(BenchmarkProperties.builder()
				.className("Unmeasured").methodName("m").startTime(1).endTime(2).includeMemory(true).build());

		assertThat(registry.find(MicrometerBenchmarkListener.METRIC_NAME).tag("class", "Unmeasured").timer())
				.isNotNull();
		assertThat(registry.find(MicrometerBenchmarkListener.ALLOCATED_METRIC_NAME)
				.tag("class", "Unmeasured").summary()).isNull();
	}

	/**
	 * Builds a provider that always gives the registry.
	 */
	@SuppressWarnings("unchecked")
	private static ObjectProvider<MeterRegistry> providerOf(MeterRegistry meters) {
		ObjectProvider<MeterRegistry> provider = mock(ObjectProvider.class);
		when(provider.getIfAvailable()).thenReturn(meters);
		return provider;
	}

	/**
	 * Records the time also when the method throws, since the log line is written then too.
	 */
	@Test
	void aMethodThatThrowsIsAlsoPublished() {
		assertThatThrownBy(measured::fails).isInstanceOf(IllegalStateException.class);

		assertThat(registry.get(MicrometerBenchmarkListener.METRIC_NAME)
				.tag("method", "fails").timer().count()).isPositive();
	}

	/**
	 * Does nothing when the application has no registry.
	 */
	@Test
	@SuppressWarnings("unchecked")
	void withoutARegistryNothingIsPublished() {
		ObjectProvider<MeterRegistry> none = mock(ObjectProvider.class);
		when(none.getIfAvailable()).thenReturn(null);

		new MicrometerBenchmarkListener(none).onMeasured(BenchmarkProperties.builder()
				.className("C").methodName("m").startTime(1).endTime(2).build());

		assertThat(registry.find(MicrometerBenchmarkListener.METRIC_NAME).tag("class", "C").timer()).isNull();
	}
}
