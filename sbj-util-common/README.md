# sbj-util-common

[Leer en español](README.es.md)

A small library of **opt-in annotations for Spring Boot web applications**. Each `@Enable...` annotation
switches on one cross-cutting feature (tracing, request/response logging, error handling, benchmarking,
Jackson and Swagger configuration) so that every service in a project behaves the same way without copying
configuration code.

| Annotation | What it gives you |
|---|---|
| [`@EnableTrace`](#enabletrace) | A trace id per request, available in the logs and in the response |
| [`@EnableRequestResponse`](#enablerequestresponse) | Request and response logging, masking sensitive data |
| [`@EnableException`](#enableexception) | One JSON error format for the whole application |
| [`@EnableBenchmark`](#enablebenchmark) + `@Benchmark` | Execution time and allocated memory of classes and methods |
| [`@EnableJackson`](#enablejackson) | A preconfigured Jackson 3 `ObjectMapper` |
| [`@EnableSwagger`](#enableswagger) | OpenAPI info, plus request/response examples read from JSON files |

## Requirements

* Java 21
* Spring Boot 4.x (Spring Framework 7, Jackson 3)
* Spring MVC (servlet) applications

## Installation

```xml
<dependency>
    <groupId>io.github.programming0026</groupId>
    <artifactId>sbj-util-common-annotation</artifactId>
    <version>2.0.2</version>
</dependency>
```

> [!IMPORTANT]
> **Upgrading to 2.0.2.** Validation errors no longer include the rejected value (`rejectedValue`) by default, because
> it may be sensitive data. If your clients need it, turn it on with
> `@EnableException(includeRejectedValue = true)`.
>
> The default time zone of `@EnableException` and `@EnableJackson` is now `UTC`.
>
> The default contact data of `@EnableSwagger` (`contactName`, `contactUrl`, `contactEmail`) is now
> `API Support`, `https://example.com` and `support@example.com`. Set your own values in your application.

**Previous coordinates.** Earlier versions were published as `io.github.programming0026:sbj-util-common` (2.0.0) and
`io.github.programming0026.juniverse.common:sbj-util-common` (1.0.0). Those artifacts are not updated any more: use
`io.github.programming0026:sbj-util-common-annotation`, as shown above. The root Java package
`io.github.programming0026.juniverse.common` did not change.

## Quick start

Put the annotations you need on any configuration class, usually the application class:

```java
@SpringBootApplication
@EnableTrace
@EnableException(timeZone = "America/Mexico_City")
@EnableRequestResponse(hideFields = {"password", "token"})
@EnableBenchmark
@EnableJackson
@EnableSwagger(title = "${app.name}", version = "1.0.0")
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

Every annotation is independent: use only the ones you need.

### Startup log

Each annotation writes one `INFO` line when it starts, so you can see which ones are active:

```
INFO ... TraceConfig      : Enable trace
INFO ... ReqResConfig     : Enable request response
INFO ... ExceptionConfig  : Enable exception
INFO ... BenchmarkConfig  : Enable benchmark
INFO ... JacksonConfig    : Enable objectMapper
INFO ... SwaggerConfig    : Enable swagger
```

### Placeholders

Every text attribute (`String` and `String[]`) of the `@Enable...` annotations, and `excludeMethods` of
`@Benchmark`, accepts Spring placeholders:

```java
@EnableSwagger(title = "${app.name}", version = "${app.version:1.0.0}")
@EnableRequestResponse(hideFields = {"${app.secret-field}"})
```

If a placeholder has no value and no default (`${name:default}`), the application fails at startup.

---

## `@EnableTrace`

Gives every request a trace id.

* Reads the id from the request header, `X-Trace-Id` by default (`traceName`).
* If the header is missing, or the value is not safe, a new UUID is generated. A value is safe when it only
  has letters, digits, `.`, `_`, `:` or `-`, and at most 128 characters.
* Puts the id in the logging MDC under the key `TRACE_TX` and returns it in the response header, **even when
  the request fails**.
* The filter has the highest precedence, so the id is available to every other filter and handler.
* **Asynchronous requests.** A `DeferredResult` or a `Callable` is dispatched again when its result is ready, and
  the filter runs again on that dispatch with the same id, so an error of a late result still carries it.
* **`@Async` and executors.** `@EnableTrace` registers a `TaskDecorator` that copies the MDC to the thread that
  runs the task. Spring Boot applies it to the executor of `@Async`. An executor that you create yourself needs
  `executor.setTaskDecorator(new MdcTaskDecorator())`.
* **`@Scheduled`.** The same decorator is applied to the scheduler. No request starts a scheduled method, so each
  run gets a new trace id. The same happens to any task that is submitted from a thread without a trace id.
* **`CompletableFuture.runAsync` without an executor.** It runs in the common pool of the JVM, which the library
  cannot reach, so the trace id is lost. Pass the executor of Spring, which has the decorator:
  `CompletableFuture.runAsync(task, applicationTaskExecutor)`.
* **Timeout of an asynchronous request.** If a `DeferredResult` or a `Callable` does not finish in time, the client
  gets a `503` with the usual error body and its trace id, and the response is logged once.
* **Calls to other services.** The trace id also goes out in the header (`traceName`) of the calls that the service
  makes with `RestClient` and `WebClient`, so the next service keeps the same id in its logs. It works for the
  clients that Spring Boot builds, so inject `RestClient.Builder` or `WebClient.Builder`; a client made with
  `RestClient.create()` does not have it. Each one is used only when the application has that client, so the
  library adds no dependency. A header that the call already has is kept, and a call made outside of a request has
  no trace id to send. With `WebClient` the id is read when the call is subscribed, so a pipeline that subscribes
  from another thread goes without it. To add it by hand: `new TraceClientInterceptor("X-Trace-Id")` for
  `RestClient`, and `new TraceExchangeFilter("X-Trace-Id")` for `WebClient`. `RestTemplate` is not configured,
  because Spring marks it for removal in Spring Framework 8; if you still use one, add the interceptor to it
  yourself with `restTemplate.getInterceptors().add(new TraceClientInterceptor("X-Trace-Id"))`.

| Attribute | Default | Description |
|---|---|---|
| `traceName` | `X-Trace-Id` | Name of the header that carries the id |

To print the id in your logs, use `%X{TRACE_TX}` in the pattern, or include the logging file provided by
the library in your `logback-spring.xml`:

```xml
<configuration>
    <include resource="io/github/programming0026/juniverse/common/logging/log.xml"/>
</configuration>
```

The log file is always written in UTF-8. The console uses the charset of Spring Boot
(`logging.charset.console`), UTF-8 by default. If accents look garbled in a Windows console (`P├®rez` instead
of `Pérez`), the console is not reading UTF-8: either set its code page to UTF-8 or set
`logging.charset.console` to the one of the console, for example `cp850`.

## `@EnableRequestResponse`

Logs every request and response (method, URL, headers and body) without blocking the request: the log is
written by a small background thread pool, and the MDC (including the trace id) is copied to it. Requests whose
result is ready later (`DeferredResult`, `Callable`) are logged once, when the response is complete.

```
REQUEST  - Ip: 10.0.0.5 | Method: POST | Url: /api/login?token=******** | Headers:{Authorization=********} | Body:{"user":"ana","password":"********"}
RESPONSE - Status:200 | Headers:{...} | Body:{"token":"********"}
```

| Attribute | Default | Description |
|---|---|---|
| `excludeUrls` | `/v3/api-docs/**`, `/v3/api-docs.yaml`, `/swagger-ui/**`, `/swagger-ui.html`, `/actuator/**` | Spring path patterns (`*` inside a segment, `**` any number of segments, e.g. `/**/health`). Requests whose path matches are not logged. A value without `/` or `*` (e.g. `docs`) still works as a substring but is deprecated and logs a warning. With an empty list everything is logged |
| `hideFields` | `{}` | JSON fields masked in the request **and** response bodies |
| `hideRequestFields` | `{}` | JSON fields masked **only** in the request body (added to `hideFields`) |
| `hideResponseFields` | `{}` | JSON fields masked **only** in the response body (added to `hideFields`) |
| `hideHeaders` | `Authorization`, `Proxy-Authorization`, `Cookie`, `Set-Cookie`, `X-Api-Key`, `X-Auth-Token`, `X-Csrf-Token`, `X-Xsrf-Token` | Headers whose value is masked (request and response). Setting it **replaces** the list |
| `additionalHideHeaders` | `{}` | More headers to mask, added to `hideHeaders` so the default list is kept |
| `hideParams` | `access_token`, `token`, `password`, `api_key`, `apikey`, `secret`, `client_secret`, `refresh_token`, `id_token` | Query parameters whose value is masked in the logged URL. Setting it **replaces** the list |
| `additionalHideParams` | `{}` | More parameters to mask, added to `hideParams` so the default list is kept |
| `maxBodySize` | `1048576` (1 MB) | Bodies larger than this many bytes are truncated in the log, at the last whole character, so a character of several bytes is never split. `0` or less means no limit |

All names are compared ignoring case.

**How masking works**

* Strings, booleans, objects and arrays are replaced by `********`; numbers by `00000000`; `null` is left as
  it is.
* Fields are found at any depth, also inside arrays, and the original formatting is kept.
* Truncated or malformed bodies are still masked.
* Bodies are read as UTF-8, unless the `Content-Type` declares another charset.

The client IP is taken from `X-Forwarded-For`, `Proxy-Client-IP`, `WL-Proxy-Client-IP`, `HTTP_CLIENT_IP` or
`HTTP_X_FORWARDED_FOR`, in that order, and finally from the connection.

## `@EnableException`

Registers a global exception handler (`@RestControllerAdvice`) so that every error has the same JSON shape
(content type `application/problem+json`).

```json
{
  "status": 409,
  "title": "Conflict",
  "timestamp": "2026-12-18T16:15:30.123Z",
  "error": "Conflict",
  "message": "already exists",
  "path": "/api/users",
  "trace": "3d8cba78-ab24-4371-b431-1549dceba3cc"
}
```

| Attribute | Default | Description |
|---|---|---|
| `timeZone` | `UTC` | Time zone of the `timestamp` |
| `timestampWithOffset` | `true` | `true` writes the timestamp with its offset (`2026-12-18T16:15:30.123Z`), `false` writes the local date and time only (`2026-12-18T16:15:30.123`) |
| `includeRejectedValue` | `false` | `true` adds the rejected value to each validation error, as `rejectedValue`. The value may be sensitive, and `hideFields` does not mask it in the log by the name of the original field |

| Exception | Response |
|---|---|
| `ServiceException` | The status you give it, and its message |
| `MethodArgumentNotValidException`, `ConstraintViolationException` | 400, with an `errors` list (`field`, `message`; also `rejectedValue` with `includeRejectedValue = true`) |
| `MethodArgumentTypeMismatchException` | 400, naming the parameter and the expected type |
| `HttpMessageNotReadableException` (malformed JSON) | 400 |
| Spring MVC errors with a 4xx status (404, 405, 415...) | They keep their status and headers |
| Any other exception | 500 with a generic message, the detail is only logged |

Throw `ServiceException` from your code to return a specific status:

```java
throw new ServiceException(HttpStatus.CONFLICT, "already exists");
```

## `@EnableBenchmark`

Enables the aspect that measures execution time and allocated memory. Then mark what you want to measure with
`@Benchmark`:

```java
@Benchmark(excludeMethods = {"health"})
@Service
public class OrderService { ... }          // every method, except health()

@Benchmark(includeMemory = false)
public void recalculate() { ... }          // only this method
```

```
BENCHMARK - OrderService.create | Time: 00:00:00:042 | Allocated: 1.25 MB | JVM Heap: 210.50 MB of 4.00 GB
```

| `@Benchmark` attribute | Default | Description |
|---|---|---|
| `includeMemory` | `true` | Also measures the memory that the method allocated |
| `excludeMethods` | `{}` | Methods that are not measured (only when `@Benchmark` is on a class) |

The measure is logged even if the method throws.

`Allocated` is the number of bytes that the thread that runs the method allocated during the call (a small method
shows `B` or `KB`, a big one `MB`). The garbage collector and the other threads do not change it, and it never goes
down. It does not count what the method allocates in other threads, and it needs the HotSpot extension of the JVM;
where the JVM cannot tell, the line shows `Allocated: n/a` and nothing else fails.

`JVM Heap` is different: it is the heap that the whole JVM uses at that moment, and the most that it can grow to
(`-Xmx`). It is shared by every thread and the garbage collector changes it, so it does not say what the method
did, but how loaded the JVM was when it ended. It is only in the log; Micrometer already publishes it in the
`jvm.memory.*` metrics.

### Metrics

When the application has Micrometer (for example with `spring-boot-starter-micrometer-metrics`), the time of each
measured method is also published in its `MeterRegistry` as the timer `sbj.benchmark`, with the tags `class` and
`method`. It appears in `/actuator/metrics/sbj.benchmark` and in any monitoring system that Micrometer exports to.
The allocated bytes are published as the summary `sbj.benchmark.allocated`, in bytes and with the same tags, when
they were measured. They are recorded also when the method throws. Without Micrometer nothing changes and the
library adds no dependency.

To send the times somewhere else, declare a bean that implements `BenchmarkListener`; each one receives the
metrics of every execution. A listener that throws is logged and does not affect the measured method.

## `@EnableJackson`

Registers a Jackson 3 `ObjectMapper` bean named `customObjectMapper`. The java.time and JDK 8 modules are
part of Jackson 3 and need no registration.

| Attribute | Default | Description |
|---|---|---|
| `timeZone` | `UTC` | Default time zone |
| `serializationInclusion` | `NON_NULL` | Which properties are written |
| `writeDatesAsTimestamps` | `false` | Dates as numbers instead of ISO text |
| `failOnUnknownProperties` | `false` | Fail when the JSON has unknown properties |
| `failOnNullForPrimitives` | `true` | Fail when a `null` is read into a primitive |
| `acceptEmptyStringAsNull` | `true` | Read an empty string as `null` for objects |

## `@EnableSwagger`

Builds the OpenAPI information and adds **request and response examples read from JSON files**, which is much
easier than writing them with Swagger annotations.

| Attribute | Default | Description |
|---|---|---|
| `title` | `Title` | API title |
| `version` | `1.0.0` | API version |
| `description` | `Description` | API description |
| `contactName`, `contactUrl`, `contactEmail` | `API Support`, `https://example.com`, `support@example.com` | Contact data |
| `folderName` | `swagger-examples` | Classpath folder where the example files are |

### Example files

1. Tag your controller: `@Tag(name = "customers")`.
2. Create `src/main/resources/swagger-examples/customers.json`. **The file name is the tag name.**
3. Describe the operations. `id` is compared, ignoring case, with the `operationId` of the endpoint (by
   default the method name):

```json
{
  "operations": [
    {
      "id": "create",
      "requests": [
        { "description": "NEW_CUSTOMER",
          "example": { "name": "Ana Torres", "email": "ana@example.com" } }
      ],
      "responses": [
        { "statusCode": 201, "description": "CREATED",
          "example": { "id": 1, "name": "Ana Torres", "email": "ana@example.com" } },
        { "statusCode": 400, "description": "INVALID_DATA",
          "example": { "status": 400, "title": "Bad Request", "message": "The data provided is invalid.",
                       "path": "/api/customers" } },
        { "statusCode": 409, "description": "EMAIL_ALREADY_EXISTS",
          "example": { "status": 409, "title": "Conflict", "message": "A customer with that email already exists",
                       "path": "/api/customers" } }
      ]
    },
    {
      "id": "findById",
      "responses": [
        { "statusCode": 404, "description": "NOT_FOUND",
          "example": { "status": 404, "title": "Not Found", "message": "Customer 99 not found",
                       "path": "/api/customers/99" } }
      ]
    }
  ]
}
```

Rules:

* The examples are added to the request body and responses that springdoc already generated, so the real
  schema, description and `required` flag are kept.
* The responses springdoc generated are **kept**, and the ones in the file are added to them: a status that
  springdoc already generated receives the examples, and a status it did not generate (for example the 400
  above) is created (see the error schema below). To keep only the statuses of the file, add `"replaceResponses": true` to
  the operation.
* Any entry of `requests` or `responses` can have `"schema": "ErrorResponse"`: the name of a schema that is
  already in the components of the OpenAPI document. It is used as the schema of that request body or
  response. If the schema does not exist, it is ignored and a warning is logged.
* **Error schema:** when `@EnableException` is also used, the library adds the schema `ServiceErrorResponse` to
  the components of the document. It describes the error body of the exception handler (`status`, `title`,
  `timestamp`, `error`, `message`, `path`, `trace` and, for validation errors, `errors`; `rejectedValue` only with `includeRejectedValue = true`). It is used by default
  for every response of the file with status 400 or higher that has no schema yet, so the 400 above is
  documented with the real error shape. A `"schema"` in the file, or a schema that springdoc already
  generated, takes precedence. If your document already has a schema with that name, it is left as it is.
* Several entries with the same `statusCode` become several examples of that response.
* `requests` and `responses` are optional (a `GET` has no `requests`).
* A file that is not valid JSON is skipped and an error is logged; the rest of the document is built normally.

## Utilities

| Class | Description |
|---|---|
| `Transformer<D, E>` | Interface to convert an entity into a DTO, with a default method for lists (`null` gives an empty list) |
| `Try<T>` | The outcome of an operation that may throw: a success with a value, or a failure with the exception |
| `Result<T, E>` | The outcome of an operation with a typed error: a success with a value, or a failure with an error of your own type |
| `DateUtil` | Formats milliseconds and `LocalDateTime` values (`yyyy-MM-dd HH:mm:ss` by default) and durations as `HH:mm:ss:SSS` |
| `ServiceException` | Runtime exception with an HTTP status, used by the exception handler |

`Transformer`, `Try` and `Result` are in the package `io.github.programming0026.juniverse.common.pattern`.

### `Try`

Wraps a call that may throw, even a checked exception, so the failure is a value and not a `try`/`catch`:

```java
int port = Try.of(() -> Integer.parseInt(text))
        .onFailure(error -> log.warn("Invalid port: {}", error.getMessage()))
        .getOrElse(8080);
```

`map`, `flatMap` and `recover` also capture what their function throws. `get()` on a failure throws the same
exception when it is unchecked, and a `NoSuchElementException` when it is checked. `getCause()` on a success
throws `UnsupportedOperationException`.

### `Result`

Like `Try`, but the error is any type, so a rule that is not met does not need an exception. It is a sealed
interface, so a `switch` over its two variants needs no `default`:

```java
Result<User, String> found = Result.fromOptional(repository.findById(id), () -> "User not found: " + id);

String message = switch (found.filter(User::active, user -> "User is disabled: " + user.name())) {
    case Result.Success<User, String>(var user) -> "Hello " + user.name();
    case Result.Failure<User, String>(var error) -> error;
};
```

| Method | What it does |
|---|---|
| `success`, `failure`, `of`, `fromOptional` | Create a result. `of` captures an exception as the error |
| `map`, `flatMap`, `mapError`, `filter`, `zip` | Transform it; a failure goes through unchanged |
| `recover`, `recoverWith` | Replace a failure with a value or with another result |
| `fold`, `getOrElse`, `getOrElseGet`, `orElseThrow`, `getError` | Get out of it |
| `peek`, `peekError`, `toOptional`, `stream` | Look at it or convert it |
| `sequence` | Joins a list of results; it stops at the first failure |

Neither the value nor the error of a `Result` can be `null`. If the supplier of `Result.of` returns `null`, the
result is a failure with a `NullPointerException`.

## Building

```bash
mvn verify
```

`verify` runs the unit and integration tests, and fails if the code does not meet:

* at least 80 % of the code complexity covered by tests (JaCoCo);
* no violations of `config/checkstyle.xml`.

## License

This project is licensed under the [Apache License 2.0](LICENSE).
