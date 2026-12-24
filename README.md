# sbj-util-common-annotation

[Leer en español](README.es.md)

Opt-in annotations for **Spring Boot 4** web applications. One `@Enable...` annotation switches on one
cross-cutting feature, so every service of a project logs, traces and fails in the same way without copying
configuration code. This repository holds the library and an example that uses it.

| Folder | What it is |
|---|---|
| [`sbj-util-common`](sbj-util-common) | The library (`io.github.programming0026:sbj-util-common-annotation`) |
| [`sbj-util-common-example`](sbj-util-common-example) | A customers CRUD with H2, built with a clean (hexagonal) architecture, that shows every annotation working |

## The library

| Annotation | What it gives you |
|---|---|
| `@EnableTrace` | A trace id per request, in the logs and in the response |
| `@EnableRequestResponse` | Request and response logging that masks sensitive fields, headers and URL parameters |
| `@EnableException` | One JSON error format for the whole application |
| `@EnableBenchmark` + `@Benchmark` | Execution time and allocated memory of classes and methods |
| `@EnableJackson` | A preconfigured Jackson 3 `ObjectMapper` |
| `@EnableSwagger` | OpenAPI information, plus request and response examples read from JSON files |

Requirements: Java 21, Spring Boot 4.x and a Spring MVC (servlet) application.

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
> The default time zone of `@EnableException` and `@EnableJackson` is now `UTC` instead of `America/Mexico_City`.
> To keep the previous one, set `timeZone = "America/Mexico_City"` on each annotation.
>
> The default contact data of `@EnableSwagger` (`contactName`, `contactUrl`, `contactEmail`) is now
> `API Support`, `https://example.com` and `support@example.com`. Set your own values in your application.

**Previous coordinates.** Earlier versions were published as `io.github.programming0026:sbj-util-common` (2.0.0) and
`io.github.programming0026.juniverse.common:sbj-util-common` (1.0.0). Those artifacts are not updated any more: use
`io.github.programming0026:sbj-util-common-annotation`, as shown above. The root Java package
`io.github.programming0026.juniverse.common` did not change.

```java
@SpringBootApplication
@EnableTrace
@EnableException
@EnableRequestResponse(hideFields = {"password"})
public class Application { ... }
```

The attributes, defaults and rules of each annotation are in the
[library README](sbj-util-common/README.md).

## Try the example

```bash
# 1. install the library in your local Maven repository
cd sbj-util-common
mvn install -DskipTests

# 2. start the example
cd ../sbj-util-common-example
mvn spring-boot:run
```

Then open <http://localhost:8080/swagger-ui.html>. The
[example README](sbj-util-common-example/README.md) lists the requests to try and what to look for in the
logs.

## Build

Each project is built on its own, there is no parent `pom.xml`. You need Java 21 and Maven.

```bash
cd sbj-util-common && mvn verify            # library
cd sbj-util-common-example && mvn verify    # example, needs the library installed
```

`verify` on the library also checks the quality rules: at least 80 % of the code complexity covered by tests
(JaCoCo) and no violations of `config/checkstyle.xml`.

## Continuous integration and releases

| Workflow | When | What it does |
|---|---|---|
| [`build.yml`](.github/workflows/build.yml) | Every push to `main` and every pull request | Verifies the library, then installs it and tests the example against it |
| [`release.yml`](.github/workflows/release.yml) | A tag `sbj-util-common-annotation-v<version>` | Checks that the tag matches the version of the `pom.xml` (and that it is not a `SNAPSHOT`) and publishes to Maven Central |

## License

[Apache License 2.0](sbj-util-common/LICENSE)
