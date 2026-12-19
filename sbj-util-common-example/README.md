# sbj-util-common-example

[Leer en español](README.es.md)

A small **customers CRUD** (Spring Boot 4, Spring Data JPA, in-memory H2) that shows how to use the
annotations of [sbj-util-common](../sbj-util-common). All the library setup is in
[`ExampleApplication`](src/main/java/io/github/programming0026/juniverse/example/ExampleApplication.java).

## Architecture

The code follows a **clean (hexagonal) architecture**: the business is in the center and the dependencies
always point inwards.

```
customer/
├── domain/                  the business: no framework, no HTTP, no database
│   ├── Customer                 immutable record
│   ├── CustomerNotFoundException, EmailAlreadyUsedException
├── application/             what the application does
│   ├── CustomerService          the use cases, plain Java
│   └── port/
│       ├── in/  CustomerUseCases, CustomerCommand     what the outside can ask
│       └── out/ CustomerRepository                    what the application needs
└── infrastructure/          the adapters, one folder for each technology
    ├── web/          CustomerController, CustomerRequest/Response, CustomerResponseMapper,
    │                 CustomerExceptionHandler
    ├── persistence/  CustomerPersistenceAdapter, CustomerEntity, CustomerJpaRepository
    └── config/       CustomerConfig (wires the use cases), CustomerDataLoader
```

* **`domain`** does not know Spring, JPA, HTTP or the library. A missing customer is a
  `CustomerNotFoundException`, not a 404.
* **`application`** has the use cases and the ports. It only depends on the domain, so
  [`CustomerServiceTest`](src/test/java/io/github/programming0026/juniverse/example/customer/application/CustomerServiceTest.java)
  tests it with plain objects and an in-memory repository, without Spring or a database.
* **`infrastructure`** has everything that uses a technology. `web` and `persistence` do not know each
  other: the web calls the input port, and the persistence implements the output port.
* The rule is checked by
  [`ArchitectureTest`](src/test/java/io/github/programming0026/juniverse/example/customer/ArchitectureTest.java)
  (ArchUnit): if a class of the domain imports Spring, or the application imports the infrastructure, the build
  fails.

## Run it

Requirements: Java 21 and Maven.

1. Install the library in your local Maven repository (once, and again after changing it):
   ```bash
   cd ../sbj-util-common
   mvn install -DskipTests
   ```
2. Start the example:
   ```bash
   mvn spring-boot:run
   ```
3. Open the Swagger UI at <http://localhost:8080/swagger-ui.html>. Two customers are created at startup.

The data lives in memory: it is lost when the application stops.

## Try it

```bash
# create (the trace id is returned in the X-Trace-Id header)
curl -i -X POST localhost:8080/api/customers -H "Content-Type: application/json" \
  -d '{"name":"Ana Torres","email":"new@example.com","taxId":"TOAA800101ABC"}'

# list, with your own trace id and a token in the URL
curl -i "localhost:8080/api/customers?access_token=abc123" -H "X-Trace-Id: my-trace-1"

# errors: 400 with the list of errors, 404, 409
curl -s -X POST localhost:8080/api/customers -H "Content-Type: application/json" \
  -d '{"name":"","email":"x","taxId":"1"}'
curl -s localhost:8080/api/customers/99
```

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/customers` | Creates a customer (201) |
| `GET` | `/api/customers` | Lists the customers |
| `GET` | `/api/customers/{id}` | Gets one customer (404 if it does not exist) |
| `PUT` | `/api/customers/{id}` | Replaces a customer |
| `DELETE` | `/api/customers/{id}` | Deletes a customer (204) |

## Logs

Every request writes a `REQUEST` and a `RESPONSE` line, and the application writes one `Enable ...` line per
annotation when it starts (`Enable trace`, `Enable swagger`...). The log goes to the console and to
`logs/application.log`. That path is relative to the directory where the application starts: from the command
line it is the project folder, and from an IDE it may be `target/logs/`.

If accents look garbled in a Windows console (`P├®rez` instead of `Pérez`), the console is not reading UTF-8.
Change its code page to UTF-8, or set `logging.charset.console` (for example to `cp850`) in `application.yml`.
The log file is always UTF-8.

## What each annotation does here

| Annotation | Where | What you can see |
|---|---|---|
| `@EnableTrace` | `ExampleApplication` | Every response has `X-Trace-Id`. Send your own and it is kept; a value that is not safe is replaced. The id appears in every log line (`[trace-id]`), because [`logback-spring.xml`](src/main/resources/logback-spring.xml) includes the `log.xml` of the library |
| `@EnableException` | `ExampleApplication`, `CustomerExceptionHandler` | The domain exceptions do not know HTTP: `CustomerExceptionHandler` turns them into a 404 and a 409 with the library handler. An invalid body gives a 400 with `errors`. All errors have the same JSON, with `trace` and a `timestamp` in the configured time zone |
| `@EnableRequestResponse` | `ExampleApplication` | `REQUEST` and `RESPONSE` log lines. `taxId` is masked in both bodies (`hideFields`), `access_token` in the URL and `Authorization` in the headers are masked by default, and `X-Example-Key` is added with `additionalHideHeaders` |
| `@EnableBenchmark` + `@Benchmark` | `ExampleApplication`, `CustomerController` | A `BENCHMARK - CustomerController.findAll \| Time: ...` line for each request. It is on the web adapter so the application layer has no library annotations |
| `@EnableJackson` | `ExampleApplication` | A preconfigured `ObjectMapper`; dates are written as ISO text |
| `@EnableSwagger` | `ExampleApplication`, [`customers.json`](src/main/resources/swagger-examples/customers.json) | OpenAPI title, version and description from the `swagger.*` properties of `application.yml` (filled in from the `pom.xml`), plus request and response examples read from the JSON file. The 400, 404 and 409 examples use the `ServiceErrorResponse` schema that the library adds |
| `Transformer` | `CustomerResponseMapper` | Converts a domain customer into its response, one or a whole list |
| Placeholders | `ExampleApplication` | `${swagger.title}`, `${swagger.version}`, `${swagger.description}` and `${app.time-zone}` come from `application.yml` |

## Tests

```bash
mvn verify
```

On Windows, stop the application before `verify`: a running application locks the jar and the packaging fails.
`mvn test` is not affected.

[`CustomerApiTest`](src/test/java/io/github/programming0026/juniverse/example/CustomerApiTest.java) starts the
whole application and checks the CRUD, the trace id, the error format, the OpenAPI examples, and that
`taxId`, the token in the URL and the headers do not reach the logs. `CustomerServiceTest` tests the use cases
without Spring, and `ArchitectureTest` checks the dependency rule.
