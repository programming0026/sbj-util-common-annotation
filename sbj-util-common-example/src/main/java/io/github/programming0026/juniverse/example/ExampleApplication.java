package io.github.programming0026.juniverse.example;

import io.github.programming0026.juniverse.common.autoconfigure.EnableBenchmark;
import io.github.programming0026.juniverse.common.autoconfigure.EnableException;
import io.github.programming0026.juniverse.common.autoconfigure.EnableJackson;
import io.github.programming0026.juniverse.common.autoconfigure.EnableRequestResponse;
import io.github.programming0026.juniverse.common.autoconfigure.EnableSwagger;
import io.github.programming0026.juniverse.common.autoconfigure.EnableTrace;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Customers CRUD. Every annotation below switches on one feature of sbj-util-common.
 *
 * @author Java Universe
 */
@SpringBootApplication
// A trace id per request: read from X-Trace-Id (or generated), put in the logs and in the response
@EnableTrace
// One JSON error format for the whole application
@EnableException(timeZone = "${app.time-zone}")
// Logs every request and response. taxId is masked in both bodies, and the API key header is added
// to the headers that are masked by default (Authorization, Cookie, ...)
@EnableRequestResponse(
        hideFields = {"taxId"},
        additionalHideHeaders = {"X-Example-Key"})
// Logs the execution time and memory of the classes and methods marked with @Benchmark
@EnableBenchmark
// A preconfigured Jackson 3 ObjectMapper
@EnableJackson(timeZone = "${app.time-zone}")
// OpenAPI information, and examples read from src/main/resources/swagger-examples/*.json
@EnableSwagger(
        title = "${swagger.title}",
        version = "${swagger.version}",
        description = "${swagger.description}",
        contactName = "Example",
        contactUrl = "https://github.com/programming0026",
        contactEmail = "example@example.com")
public class ExampleApplication {

    /**
     * Starts the application.
     *
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(ExampleApplication.class, args);
    }
}
