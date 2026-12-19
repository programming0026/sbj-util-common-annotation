# sbj-util-common-example

[Read in English](README.md)

Un **CRUD de clientes** pequeño (Spring Boot 4, Spring Data JPA, H2 en memoria) que muestra cómo usar las
anotaciones de [sbj-util-common](../sbj-util-common). Toda la configuración de la
librería está en
[`ExampleApplication`](src/main/java/io/github/programming0026/juniverse/example/ExampleApplication.java).

## Arquitectura

El código sigue una **arquitectura limpia (hexagonal)**: el negocio está en el centro y las dependencias
siempre apuntan hacia adentro.

```
customer/
├── domain/                  el negocio: sin framework, sin HTTP, sin base de datos
│   ├── Customer                 record inmutable
│   ├── CustomerNotFoundException, EmailAlreadyUsedException
├── application/             lo que hace la aplicación
│   ├── CustomerService          los casos de uso, Java puro
│   └── port/
│       ├── in/  CustomerUseCases, CustomerCommand     lo que se le puede pedir
│       └── out/ CustomerRepository                    lo que la aplicación necesita
└── infrastructure/          los adaptadores, una carpeta por tecnología
    ├── web/          CustomerController, CustomerRequest/Response, CustomerResponseMapper,
    │                 CustomerExceptionHandler
    ├── persistence/  CustomerPersistenceAdapter, CustomerEntity, CustomerJpaRepository
    └── config/       CustomerConfig (conecta los casos de uso), CustomerDataLoader
```

* **`domain`** no conoce Spring, JPA, HTTP ni la librería. Un cliente que no existe es una
  `CustomerNotFoundException`, no un 404.
* **`application`** tiene los casos de uso y los puertos. Solo depende del dominio, así que
  [`CustomerServiceTest`](src/test/java/io/github/programming0026/juniverse/example/customer/application/CustomerServiceTest.java)
  lo prueba con objetos simples y un repositorio en memoria, sin Spring ni base de datos.
* **`infrastructure`** tiene todo lo que usa una tecnología. `web` y `persistence` no se conocen: la web
  llama al puerto de entrada, y la persistencia implementa el puerto de salida.
* La regla la comprueba
  [`ArchitectureTest`](src/test/java/io/github/programming0026/juniverse/example/customer/ArchitectureTest.java)
  (ArchUnit): si una clase del dominio importa Spring, o la aplicación importa la infraestructura, el build
  falla.

## Ejecutarlo

Requisitos: Java 21 y Maven.

1. Instala la librería en tu repositorio local de Maven (una vez, y de nuevo si la cambias):
   ```bash
   cd ../sbj-util-common
   mvn install -DskipTests
   ```
2. Arranca el ejemplo:
   ```bash
   mvn spring-boot:run
   ```
3. Abre Swagger UI en <http://localhost:8080/swagger-ui.html>. Al iniciar se crean dos clientes.

Los datos viven en memoria: se pierden al detener la aplicación.

## Pruébalo

```bash
# crear (el trace id vuelve en el header X-Trace-Id)
curl -i -X POST localhost:8080/api/customers -H "Content-Type: application/json" \
  -d '{"name":"Ana Torres","email":"new@example.com","taxId":"TOAA800101ABC"}'

# listar, con tu propio trace id y un token en la URL
curl -i "localhost:8080/api/customers?access_token=abc123" -H "X-Trace-Id: my-trace-1"

# errores: 400 con la lista de errores, 404, 409
curl -s -X POST localhost:8080/api/customers -H "Content-Type: application/json" \
  -d '{"name":"","email":"x","taxId":"1"}'
curl -s localhost:8080/api/customers/99
```

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/customers` | Crea un cliente (201) |
| `GET` | `/api/customers` | Lista los clientes |
| `GET` | `/api/customers/{id}` | Obtiene un cliente (404 si no existe) |
| `PUT` | `/api/customers/{id}` | Reemplaza un cliente |
| `DELETE` | `/api/customers/{id}` | Elimina un cliente (204) |

## Logs

Cada petición escribe una línea `REQUEST` y otra `RESPONSE`, y la aplicación escribe una línea `Enable ...` por
cada anotación al iniciar (`Enable trace`, `Enable swagger`...). El log va a la consola y a
`logs/application.log`. Esa ruta es relativa al directorio desde el que se inicia la aplicación: desde la línea
de comandos es la carpeta del proyecto, y desde un IDE puede ser `target/logs/`.

Si en una consola de Windows los acentos se ven mal (`P├®rez` en lugar de `Pérez`), la consola no está leyendo
UTF-8. Cambia su página de códigos a UTF-8, o define `logging.charset.console` (por ejemplo `cp850`) en
`application.yml`. El archivo de log siempre es UTF-8.

## Qué hace cada anotación aquí

| Anotación | Dónde | Qué puedes ver |
|---|---|---|
| `@EnableTrace` | `ExampleApplication` | Cada respuesta trae `X-Trace-Id`. Si envías el tuyo se conserva; un valor no seguro se reemplaza. El id aparece en cada línea del log (`[trace-id]`), porque [`logback-spring.xml`](src/main/resources/logback-spring.xml) incluye el `log.xml` de la librería |
| `@EnableException` | `ExampleApplication`, `CustomerExceptionHandler` | Las excepciones del dominio no conocen HTTP: `CustomerExceptionHandler` las convierte en un 404 y un 409 con el manejador de la librería. Un cuerpo inválido da un 400 con `errors`. Todos los errores tienen el mismo JSON, con `trace` y un `timestamp` en la zona horaria configurada |
| `@EnableRequestResponse` | `ExampleApplication` | Líneas de log `REQUEST` y `RESPONSE`. `taxId` se enmascara en ambos cuerpos (`hideFields`), `access_token` en la URL y `Authorization` en los headers se enmascaran por defecto, y `X-Example-Key` se agrega con `additionalHideHeaders` |
| `@EnableBenchmark` + `@Benchmark` | `ExampleApplication`, `CustomerController` | Una línea `BENCHMARK - CustomerController.findAll \| Time: ...` por cada petición. Está en el adaptador web para que la capa de aplicación no tenga anotaciones de la librería |
| `@EnableJackson` | `ExampleApplication` | Un `ObjectMapper` preconfigurado; las fechas se escriben como texto ISO |
| `@EnableSwagger` | `ExampleApplication`, [`customers.json`](src/main/resources/swagger-examples/customers.json) | Título, versión y descripción de OpenAPI desde las propiedades `swagger.*` de `application.yml` (se completan desde el `pom.xml`), y ejemplos de request y response leídos del archivo JSON. Los ejemplos 400, 404 y 409 usan el esquema `ServiceErrorResponse` que agrega la librería |
| `Transformer` | `CustomerResponseMapper` | Convierte un cliente del dominio en su respuesta, uno o una lista completa |
| Placeholders | `ExampleApplication` | `${swagger.title}`, `${swagger.version}`, `${swagger.description}` y `${app.time-zone}` vienen de `application.yml` |

## Pruebas

```bash
mvn verify
```

En Windows, detén la aplicación antes de `verify`: una aplicación en ejecución bloquea el jar y el empaquetado
falla. `mvn test` no se ve afectado.

[`CustomerApiTest`](src/test/java/io/github/programming0026/juniverse/example/CustomerApiTest.java) arranca toda
la aplicación y comprueba el CRUD, el trace id, el formato de los errores, los ejemplos de OpenAPI, y que
`taxId`, el token de la URL y los headers no lleguen a los logs. `CustomerServiceTest` prueba los casos de
uso sin Spring, y `ArchitectureTest` comprueba la regla de dependencias.
