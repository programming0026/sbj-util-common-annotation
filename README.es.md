# sbj-util-common-annotation

[Read in English](README.md)

Anotaciones opt-in para aplicaciones web con **Spring Boot 4**. Cada anotación `@Enable...` activa una
funcionalidad transversal, así que todos los servicios de un proyecto registran, trazan y fallan de la misma
forma sin copiar código de configuración. Este repositorio contiene la librería y un ejemplo que la usa.

| Carpeta | Qué es |
|---|---|
| [`sbj-util-common`](sbj-util-common) | La librería (`io.github.programming0026.juniverse.common:sbj-util-common`) |
| [`sbj-util-common-example`](sbj-util-common-example) | Un CRUD de clientes con H2, con arquitectura limpia (hexagonal), que muestra cada anotación funcionando |

## La librería

| Anotación | Qué te da |
|---|---|
| `@EnableTrace` | Un trace id por request, en los logs y en la respuesta |
| `@EnableRequestResponse` | Log de request y response que enmascara campos, headers y parámetros de la URL sensibles |
| `@EnableException` | Un único formato JSON de error para toda la aplicación |
| `@EnableBenchmark` + `@Benchmark` | Tiempo de ejecución y memoria de clases y métodos |
| `@EnableJackson` | Un `ObjectMapper` de Jackson 3 preconfigurado |
| `@EnableSwagger` | Información de OpenAPI y ejemplos de request y response leídos de archivos JSON |

Requisitos: Java 21, Spring Boot 4.x y una aplicación Spring MVC (servlet).

```xml
<dependency>
    <groupId>io.github.programming0026.juniverse.common</groupId>
    <artifactId>sbj-util-common</artifactId>
    <version>1.0.0</version>
</dependency>
```

```java
@SpringBootApplication
@EnableTrace
@EnableException
@EnableRequestResponse(hideFields = {"password"})
public class Application { ... }
```

Los atributos, valores por defecto y reglas de cada anotación están en el
[README de la librería](sbj-util-common/README.es.md).

## Prueba el ejemplo

```bash
# 1. instala la librería en tu repositorio local de Maven
cd sbj-util-common
mvn install -DskipTests

# 2. arranca el ejemplo
cd ../sbj-util-common-example
mvn spring-boot:run
```

Después abre <http://localhost:8080/swagger-ui.html>. El
[README del ejemplo](sbj-util-common-example/README.es.md) lista las peticiones que puedes probar y qué
buscar en los logs.

## Compilar

Cada proyecto se compila por separado, no hay un `pom.xml` padre. Necesitas Java 21 y Maven.

```bash
cd sbj-util-common && mvn verify            # librería
cd sbj-util-common-example && mvn verify    # ejemplo, necesita la librería instalada
```

`verify` en la librería también comprueba las reglas de calidad: al menos el 80 % de la complejidad del
código cubierta por tests (JaCoCo) y ninguna violación de `config/checkstyle.xml`.

## Integración continua y releases

| Workflow | Cuándo | Qué hace |
|---|---|---|
| [`build.yml`](.github/workflows/build.yml) | Cada push a `main` y cada pull request | Verifica la librería, luego la instala y prueba el ejemplo contra ella |
| [`release.yml`](.github/workflows/release.yml) | Un tag `sbj-util-common-annotation-v<versión>` | Comprueba que el tag coincida con la versión del `pom.xml` (y que no sea `SNAPSHOT`) y publica en Maven Central |

## Licencia

[Apache License 2.0](sbj-util-common/LICENSE)
