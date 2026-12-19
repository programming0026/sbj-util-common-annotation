# sbj-util-common

[Read in English](README.md)

Una librería pequeña de **anotaciones opcionales para aplicaciones web con Spring Boot**. Cada anotación
`@Enable...` activa una funcionalidad transversal (trazabilidad, log de peticiones y respuestas, manejo de
errores, medición de rendimiento, y configuración de Jackson y Swagger) para que todos los servicios de un
proyecto se comporten igual sin copiar código de configuración.

| Anotación | Qué te da |
|---|---|
| [`@EnableTrace`](#enabletrace) | Un id de traza por petición, disponible en los logs y en la respuesta |
| [`@EnableRequestResponse`](#enablerequestresponse) | Log de peticiones y respuestas, con enmascarado de datos sensibles |
| [`@EnableException`](#enableexception) | Un único formato JSON de error para toda la aplicación |
| [`@EnableBenchmark`](#enablebenchmark) + `@Benchmark` | Tiempo de ejecución y memoria de clases y métodos |
| [`@EnableJackson`](#enablejackson) | Un `ObjectMapper` de Jackson 3 ya configurado |
| [`@EnableSwagger`](#enableswagger) | Información de OpenAPI y ejemplos de request/response leídos desde archivos JSON |

## Requisitos

* Java 21
* Spring Boot 4.x (Spring Framework 7, Jackson 3)
* Aplicaciones Spring MVC (servlet)

## Instalación

```xml
<dependency>
    <groupId>io.github.programming0026.juniverse.common</groupId>
    <artifactId>sbj-util-common</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Inicio rápido

Pon las anotaciones que necesites en cualquier clase de configuración, normalmente la clase de la aplicación:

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

Cada anotación es independiente: usa solo las que necesites.

### Log de arranque

Cada anotación escribe una línea `INFO` al iniciar, para que veas cuáles están activas:

```
INFO ... TraceConfig      : Enable trace
INFO ... ReqResConfig     : Enable request response
INFO ... ExceptionConfig  : Enable exception
INFO ... BenchmarkConfig  : Enable benchmark
INFO ... JacksonConfig    : Enable objectMapper
INFO ... SwaggerConfig    : Enable swagger
```

### Placeholders

Todos los atributos de texto (`String` y `String[]`) de las anotaciones `@Enable...`, y `excludeMethods` de
`@Benchmark`, aceptan placeholders de Spring:

```java
@EnableSwagger(title = "${app.name}", version = "${app.version:1.0.0}")
@EnableRequestResponse(hideFields = {"${app.secret-field}"})
```

Si un placeholder no tiene valor ni valor por defecto (`${nombre:valor}`), la aplicación falla al arrancar.

---

## `@EnableTrace`

Le asigna un id de traza a cada petición.

* Lee el id del header de la petición, por defecto `X-Trace-Id` (`traceName`).
* Si el header no viene, o el valor no es seguro, se genera un UUID nuevo. Un valor es seguro cuando solo
  tiene letras, dígitos, `.`, `_`, `:` o `-`, y como máximo 128 caracteres.
* Guarda el id en el MDC del log con la clave `TRACE_TX` y lo devuelve en el header de la respuesta, **incluso
  cuando la petición falla**.
* El filtro tiene la mayor precedencia, así que el id está disponible para todos los demás filtros y handlers.
* **Peticiones asíncronas.** Un `DeferredResult` o un `Callable` se despacha otra vez cuando su resultado está
  listo, y el filtro corre de nuevo en ese despacho con el mismo id, así que el error de un resultado tardío
  también lo lleva.
* **`@Async` y executors.** `@EnableTrace` registra un `TaskDecorator` que copia el MDC al hilo que ejecuta la
  tarea. Spring Boot lo aplica al executor de `@Async`. Un executor que crees tú necesita
  `executor.setTaskDecorator(new MdcTaskDecorator())`.
* **`@Scheduled`.** El mismo decorador se aplica al scheduler. Ninguna petición inicia un método programado, así que
  cada ejecución recibe un trace id nuevo. Lo mismo pasa con cualquier tarea que se envía desde un hilo sin trace id.
* **`CompletableFuture.runAsync` sin executor.** Corre en el pool común de la JVM, al que la librería no llega, así
  que el trace id se pierde. Pasa el executor de Spring, que sí tiene el decorador:
  `CompletableFuture.runAsync(task, applicationTaskExecutor)`.
* **Timeout de una petición asíncrona.** Si un `DeferredResult` o un `Callable` no termina a tiempo, el cliente
  recibe un `503` con el cuerpo de error habitual y su trace id, y la respuesta se registra una sola vez.

| Atributo | Por defecto | Descripción |
|---|---|---|
| `traceName` | `X-Trace-Id` | Nombre del header que lleva el id |

Para imprimir el id en tus logs, usa `%X{TRACE_TX}` en el patrón, o incluye el archivo de logging que trae la
librería en tu `logback-spring.xml`:

```xml
<configuration>
    <include resource="io/github/programming0026/juniverse/common/logging/log.xml"/>
</configuration>
```

El archivo de log siempre se escribe en UTF-8. La consola usa el charset de Spring Boot
(`logging.charset.console`), UTF-8 por defecto. Si en una consola de Windows los acentos se ven mal (`P├®rez` en
lugar de `Pérez`), la consola no está leyendo UTF-8: cambia su página de códigos a UTF-8 o define
`logging.charset.console` con la de la consola, por ejemplo `cp850`.

## `@EnableRequestResponse`

Registra en el log cada petición y respuesta (método, URL, headers y cuerpo) sin bloquear la petición: el log
lo escribe un pequeño pool de hilos en segundo plano, al que se copia el MDC (incluido el id de traza). Las
peticiones cuyo resultado está listo más tarde (`DeferredResult`, `Callable`) se registran una sola vez, cuando
la respuesta está completa.

```
REQUEST  - Ip: 10.0.0.5 | Method: POST | Url: /api/login?token=******** | Headers:{Authorization=********} | Body:{"user":"ana","password":"********"}
RESPONSE - Status:200 | Headers:{...} | Body:{"token":"********"}
```

| Atributo | Por defecto | Descripción |
|---|---|---|
| `excludeUrls` | `/v3/api-docs/**`, `/v3/api-docs.yaml`, `/swagger-ui/**`, `/swagger-ui.html`, `/actuator/**` | Patrones de ruta de Spring (`*` dentro de un segmento, `**` cualquier cantidad de segmentos, por ejemplo `/**/health`). Las peticiones cuya ruta coincide no se registran. Un valor sin `/` ni `*` (por ejemplo `docs`) sigue funcionando como subcadena, pero está obsoleto y registra una advertencia. Con una lista vacía se registra todo |
| `hideFields` | `{}` | Campos JSON que se enmascaran en el cuerpo de la request **y** de la response |
| `hideRequestFields` | `{}` | Campos JSON que se enmascaran **solo** en el cuerpo de la request (se suman a `hideFields`) |
| `hideResponseFields` | `{}` | Campos JSON que se enmascaran **solo** en el cuerpo de la response (se suman a `hideFields`) |
| `hideHeaders` | `Authorization`, `Proxy-Authorization`, `Cookie`, `Set-Cookie`, `X-Api-Key`, `X-Auth-Token`, `X-Csrf-Token`, `X-Xsrf-Token` | Headers cuyo valor se enmascara (request y response). Si lo asignas, **reemplaza** la lista |
| `additionalHideHeaders` | `{}` | Más headers a enmascarar, se suman a `hideHeaders` y se conserva la lista por defecto |
| `hideParams` | `access_token`, `token`, `password`, `api_key`, `apikey`, `secret`, `client_secret`, `refresh_token`, `id_token` | Parámetros de la URL cuyo valor se enmascara en el log. Si lo asignas, **reemplaza** la lista |
| `additionalHideParams` | `{}` | Más parámetros a enmascarar, se suman a `hideParams` y se conserva la lista por defecto |
| `maxBodySize` | `1048576` (1 MB) | Los cuerpos más grandes que estos bytes se truncan en el log, en el último carácter completo, así que un carácter de varios bytes nunca se parte. `0` o menos significa sin límite |

Todos los nombres se comparan sin distinguir mayúsculas.

**Cómo funciona el enmascarado**

* Los strings, booleanos, objetos y arreglos se reemplazan por `********`; los números por `00000000`; `null`
  se deja igual.
* Los campos se encuentran a cualquier profundidad, también dentro de arreglos, y se conserva el formato
  original.
* Los cuerpos truncados o mal formados también se enmascaran.
* Los cuerpos se leen como UTF-8, salvo que el `Content-Type` declare otro charset.

La IP del cliente se toma de `X-Forwarded-For`, `Proxy-Client-IP`, `WL-Proxy-Client-IP`, `HTTP_CLIENT_IP` o
`HTTP_X_FORWARDED_FOR`, en ese orden, y por último de la conexión.

## `@EnableException`

Registra un manejador global de excepciones (`@RestControllerAdvice`) para que todos los errores tengan la
misma forma JSON (tipo de contenido `application/problem+json`).

```json
{
  "status": 409,
  "title": "Conflict",
  "timestamp": "2026-12-18T10:15:30.123-06:00",
  "error": "Conflict",
  "message": "already exists",
  "path": "/api/users",
  "trace": "3d8cba78-ab24-4371-b431-1549dceba3cc"
}
```

| Atributo | Por defecto | Descripción |
|---|---|---|
| `timeZone` | `America/Mexico_City` | Zona horaria del `timestamp` |
| `timestampWithOffset` | `true` | `true` escribe el timestamp con su offset (`2026-12-18T10:15:30.123-06:00`), `false` escribe solo la fecha y hora local (`2026-12-18T10:15:30.123`) |

| Excepción | Respuesta |
|---|---|
| `ServiceException` | El código que le indiques y su mensaje |
| `MethodArgumentNotValidException`, `ConstraintViolationException` | 400, con una lista `errors` (`field`, `message`, `rejectedValue`) |
| `MethodArgumentTypeMismatchException` | 400, indicando el parámetro y el tipo esperado |
| `HttpMessageNotReadableException` (JSON mal formado) | 400 |
| Errores de Spring MVC con código 4xx (404, 405, 415...) | Conservan su código y sus headers |
| Cualquier otra excepción | 500 con un mensaje genérico; el detalle solo se escribe en el log |

Lanza `ServiceException` desde tu código para responder con un código concreto:

```java
throw new ServiceException(HttpStatus.CONFLICT, "already exists");
```

## `@EnableBenchmark`

Activa el aspecto que mide tiempo de ejecución y memoria. Después marca lo que quieras medir con
`@Benchmark`:

```java
@Benchmark(excludeMethods = {"health"})
@Service
public class OrderService { ... }          // todos los métodos, menos health()

@Benchmark(includeMemory = false)
public void recalculate() { ... }          // solo este método
```

```
BENCHMARK - OrderService.create | Time: 00:00:00:042 | Heap: 1.25 MB | Non-Heap: 0.00 MB | Total: 1.25 MB
```

| Atributo de `@Benchmark` | Por defecto | Descripción |
|---|---|---|
| `includeMemory` | `true` | También registra la memoria usada |
| `excludeMethods` | `{}` | Métodos que no se miden (solo cuando `@Benchmark` está en una clase) |

La medición se registra aunque el método lance una excepción. Los números de memoria son aproximados: son la
diferencia del heap de la JVM antes y después de la llamada, por lo que les afectan otros hilos y el
recolector de basura.

## `@EnableJackson`

Registra un bean `ObjectMapper` de Jackson 3 llamado `customObjectMapper`. Los módulos de java.time y JDK 8
vienen incluidos en Jackson 3 y no hay que registrarlos.

| Atributo | Por defecto | Descripción |
|---|---|---|
| `timeZone` | `America/Mexico_City` | Zona horaria por defecto |
| `serializationInclusion` | `NON_NULL` | Qué propiedades se escriben |
| `writeDatesAsTimestamps` | `false` | Fechas como números en lugar de texto ISO |
| `failOnUnknownProperties` | `false` | Falla si el JSON trae propiedades desconocidas |
| `failOnNullForPrimitives` | `true` | Falla si se lee un `null` en un tipo primitivo |
| `acceptEmptyStringAsNull` | `true` | Lee un string vacío como `null` en objetos |

## `@EnableSwagger`

Construye la información de OpenAPI y agrega **ejemplos de request y response leídos desde archivos JSON**, lo
cual es mucho más fácil que escribirlos con las anotaciones de Swagger.

| Atributo | Por defecto | Descripción |
|---|---|---|
| `title` | `Title` | Título de la API |
| `version` | `1.0.0` | Versión de la API |
| `description` | `Description` | Descripción de la API |
| `contactName`, `contactUrl`, `contactEmail` | `Work`, `https://work.com`, `work@mail.com` | Datos de contacto |
| `folderName` | `swagger-examples` | Carpeta del classpath donde están los archivos de ejemplos |

### Archivos de ejemplos

1. Ponle un tag a tu controlador: `@Tag(name = "customers")`.
2. Crea `src/main/resources/swagger-examples/customers.json`. **El nombre del archivo es el nombre del tag.**
3. Describe las operaciones. `id` se compara, sin distinguir mayúsculas, con el `operationId` del endpoint (por
   defecto el nombre del método):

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

Reglas:

* Los ejemplos se agregan al request body y a las respuestas que springdoc ya generó, así que se conservan el
  esquema real, la descripción y el indicador `required`.
* Las respuestas que springdoc generó se **conservan** y las del archivo se agregan a ellas: un código que
  springdoc ya generó recibe los ejemplos, y un código que no generó (por ejemplo el 400 de arriba) se crea
  (ver el esquema de error más abajo). Para dejar solo los códigos del archivo, agrega `"replaceResponses": true` a la operación.
* Cualquier entrada de `requests` o `responses` puede llevar `"schema": "ErrorResponse"`: el nombre de un
  esquema que ya está en los components del documento OpenAPI. Se usa como esquema de ese request body o de
  esa respuesta. Si el esquema no existe, se ignora y se registra una advertencia.
* **Esquema de error:** cuando también usas `@EnableException`, la librería agrega al documento el esquema
  `ServiceErrorResponse`. Describe el cuerpo de error del manejador de excepciones (`status`, `title`,
  `timestamp`, `error`, `message`, `path`, `trace` y, en los errores de validación, `errors`). Se usa por
  defecto en cada respuesta del archivo con código 400 o mayor que todavía no tenga esquema, así que el 400
  de arriba queda documentado con la forma real del error. Un `"schema"` del archivo, o un esquema que
  springdoc ya generó, tiene prioridad. Si tu documento ya tiene un esquema con ese nombre, se deja como está.
* Varias entradas con el mismo `statusCode` se convierten en varios ejemplos de esa respuesta.
* `requests` y `responses` son opcionales (un `GET` no tiene `requests`).
* Un archivo que no es JSON válido se omite y se registra un error; el resto del documento se construye con
  normalidad.

## Utilidades

| Clase | Descripción |
|---|---|
| `Transformer<D, E>` | Interfaz para convertir una entidad en un DTO, con un método por defecto para listas (`null` da una lista vacía) |
| `DateUtil` | Da formato a milisegundos y a `LocalDateTime` (`yyyy-MM-dd HH:mm:ss` por defecto) y a duraciones como `HH:mm:ss:SSS` |
| `ServiceException` | Excepción de ejecución con un código HTTP, usada por el manejador de excepciones |

## Compilación

```bash
mvn verify
```

`verify` ejecuta las pruebas unitarias y de integración, y falla si el código no cumple:

* **JaCoCo:** al menos 80 % de la complejidad del código cubierta (`target/jacoco-report`).
* **Checkstyle:** sin violaciones con `config/checkstyle.xml` (líneas de hasta 120 caracteres, Javadoc en
  inglés en tipos y campos, saltos de línea LF).

Los saltos de línea están fijados a LF en `.gitattributes`.

## Licencia

Este proyecto se distribuye bajo la [Apache License 2.0](LICENSE).
