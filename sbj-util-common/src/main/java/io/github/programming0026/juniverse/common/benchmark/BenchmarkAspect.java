package io.github.programming0026.juniverse.common.benchmark;

import io.github.programming0026.juniverse.common.autoconfigure.Benchmark;
import io.github.programming0026.juniverse.common.util.AnnotationPlaceholderResolver;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.env.Environment;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Aspect
public class BenchmarkAspect {
	/**
	 * The memory bean.
	 */
	private static final MemoryMXBean MEMORY_BEAN =
			ManagementFactory.getMemoryMXBean();
	/**
	 * The benchmarkService.
	 */
	private final BenchmarkService benchmarkService;
	/**
	 * The environment used to resolve placeholders in the annotation.
	 */
	private final Environment environment;
	/**
	 * Annotations with resolved placeholders, by target class.
	 */
	private final Map<Class<?>, Benchmark> resolvedAnnotations = new ConcurrentHashMap<>();

	/**
	 * Instantiates a new benchmark aspect.
	 *
	 * @param benchmarkService the benchmark service
	 * @param environment the environment
	 */
	public BenchmarkAspect(BenchmarkService benchmarkService, Environment environment) {
		this.benchmarkService = benchmarkService;
		this.environment = environment;
	}

	/**
	 * Aspect for methods annotated with @Benchmark.
	 *
	 * @param joinPoint The join Point
	 * @param benchmark The benchmark annotation
	 * @return the object
	 * @throws Throwable The throwable
	 */
	@Around("@annotation(benchmark)")
	public Object measureAnnotatedMethod(ProceedingJoinPoint joinPoint, Benchmark benchmark) throws Throwable {
		return executeWithBenchmark(joinPoint, benchmark.includeMemory());
	}

	/**
	 * Aspect for classes annotated with @Benchmark.
	 *
	 * @param joinPoint The join Point
	 * @return the object
	 * @throws Throwable The throwable
	 */
	@Around("""
      within(@io.github.programming0026.juniverse.common.autoconfigure.Benchmark *)
      && !@annotation(io.github.programming0026.juniverse.common.autoconfigure.Benchmark)
     """)
	public Object measureAnnotatedClass(ProceedingJoinPoint joinPoint) throws Throwable {
		Class<?> targetClass = joinPoint.getTarget().getClass();
		Benchmark benchmark = resolvedAnnotations.computeIfAbsent(targetClass, this::resolveAnnotation);

		if (benchmark != null) {
			String methodName = joinPoint.getSignature().getName();
			if (!shouldExcludeMethod(methodName, benchmark.excludeMethods())) {
				return executeWithBenchmark(joinPoint, benchmark.includeMemory());
			}
		}

		return joinPoint.proceed();
	}

	/**
	 * Finds the annotation of a class and resolves its placeholders.
	 *
	 * @param targetClass the target class
	 * @return the resolved annotation, or null if the class is not annotated
	 */
	private Benchmark resolveAnnotation(Class<?> targetClass) {
		Benchmark benchmark = AnnotationUtils.findAnnotation(targetClass, Benchmark.class);
		if (benchmark == null) {
			return null;
		}
		return AnnotationPlaceholderResolver.resolve(benchmark, environment::resolveRequiredPlaceholders);
	}

	/**
	 * Execute with benchmark.
	 *
	 * @param joinPoint the join point
	 * @param includeMemory whether to include memory metrics
	 * @return the object
	 * @throws Throwable the throwable
	 */
	private Object executeWithBenchmark(ProceedingJoinPoint joinPoint, boolean includeMemory) throws Throwable {
		String methodName = joinPoint.getSignature().getName();
		String className = joinPoint.getSignature().getDeclaringType().getSimpleName();

		long heapBefore = MEMORY_BEAN.getHeapMemoryUsage().getUsed();
		long nonHeapBefore = MEMORY_BEAN.getNonHeapMemoryUsage().getUsed();
		long memoryBefore = heapBefore + nonHeapBefore;
		long startTime = System.nanoTime();

		try {
			return joinPoint.proceed();
		} finally {

			long endTime = System.nanoTime();
			long executionTime = (endTime - startTime) / 1_000_000;
			long heapAfter = MEMORY_BEAN.getHeapMemoryUsage().getUsed();
			long nonHeapAfter = MEMORY_BEAN.getNonHeapMemoryUsage().getUsed();
			long memoryAfter = heapAfter + nonHeapAfter;
			long memoryUsed = memoryAfter - memoryBefore;
			long heapMemoryUsed = heapAfter - heapBefore;
			long nonHeapMemoryUsed = nonHeapAfter - nonHeapBefore;

			BenchmarkProperties metrics = BenchmarkProperties.builder()
					.startTime(startTime)
					.endTime(endTime)
					.methodName(methodName)
					.memoryUsedBytes(memoryUsed)
					.heapMemoryUsedBytes(heapMemoryUsed)
					.nonHeapMemoryUsedBytes(nonHeapMemoryUsed)
					.executionTimeMs(executionTime)
					.className(className)
					.includeMemory(includeMemory)
					.build();

			benchmarkService.printMetric(metrics);
		}
	}

	/**
	 * Should exclude method.
	 *
	 * @param methodName the method name
	 * @param excludeMethods the methods to exclude
	 * @return true, if successful
	 */
	private boolean shouldExcludeMethod(String methodName, String[] excludeMethods) {
		if (excludeMethods != null && excludeMethods.length > 0) {
			return Arrays.asList(excludeMethods).contains(methodName);
		}
		return false;
	}
}
