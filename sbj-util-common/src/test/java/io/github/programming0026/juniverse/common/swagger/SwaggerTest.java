package io.github.programming0026.juniverse.common.swagger;

import io.github.programming0026.juniverse.common.autoconfigure.EnableSwagger;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.servers.Server;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests of the OpenAPI configuration and of the customiser that adds the examples.
 *
 * @author Java Universe
 */
class SwaggerTest {

	/**
	 * Configuration with a title from a placeholder and a folder of examples named swagger.
	 */
	@EnableSwagger(title = "${doc.title}", contactName = "Me", folderName = "swagger")
	private static class App {
	}

	/** Examples file with an operation that has no data and another with one request and two responses. */
	private static final String JSON = """
			{"operations":[
			  {"id":"other","requests":[],"responses":[]},
			  {"id":"OP1",
			   "requests":[{"description":"req","example":{"a":1}}],
			   "responses":[{"statusCode":200,"description":"ok","example":"fine"},
			                {"statusCode":400,"description":"bad","example":"nope"}]}
			]}""";

	/**
	 * Builds a resource that has the given text and file name.
	 */
	private static Resource resource(String name, String content) {
		return new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8)) {
			@Override
			public String getFilename() {
				return name;
			}
		};
	}

	/**
	 * Builds the OpenAPI document from the annotation.
	 */
	@Test
	void swaggerConfigBuildsOpenApiFromAnnotation() {
		SwaggerConfig config = new SwaggerConfig();
		config.setEnvironment(new MockEnvironment().withProperty("doc.title", "My API"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));

		OpenAPI api = config.openAPI();

		Info info = api.getInfo();
		assertThat(info.getTitle()).isEqualTo("My API");
		assertThat(info.getVersion()).isEqualTo("1.0.0");
		assertThat(info.getContact().getName()).isEqualTo("Me");
		assertThat(api.getServers()).extracting(Server::getUrl).containsExactly("/");
	}

	/**
	 * Registers the customiser with the attributes resolved from the annotation.
	 */
	@Test
	void swaggerConfigRegistersCustomiserWithResolvedAttributes() throws IOException {
		SwaggerConfig config = new SwaggerConfig();
		config.setEnvironment(new MockEnvironment().withProperty("doc.title", "My API"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		when(resolver.getResources("classpath*:swagger/*.json")).thenReturn(new Resource[] {resource("tag1.json", JSON)});
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getServerPort()).thenReturn(80);

		OpenApiCustomiserConfig customiser = config.openApiCustomiser(request, resolver, handlerProvider(null));

		Operation operation = new Operation().operationId("op1").tags(List.of("tag1"));
		customiser.customise(new OpenAPI().addServersItem(new Server())
				.paths(new Paths().addPathItem("/a", new PathItem().get(operation))));
		assertThat(operation.getResponses()).containsKey("200");
	}

	/**
	 * Replaces the servers with the one of the request and adds the examples.
	 */
	@Test
	void customiserAddsServerAndExamples() throws IOException {
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		when(resolver.getResources(anyString())).thenReturn(new Resource[] {resource("tag1.json", JSON)});
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getScheme()).thenReturn("http");
		when(request.getServerName()).thenReturn("localhost");
		when(request.getServerPort()).thenReturn(8080);
		when(request.getContextPath()).thenReturn("/ctx");
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(request, resolver);
		customiser.setImportMetadata(AnnotationMetadata.introspect(App.class));

		Operation matched = new Operation().operationId("op1").tags(List.of("tag1"));
		Operation otherTag = new Operation().operationId("op1").tags(List.of("unknown"));
		OpenAPI api = new OpenAPI().addServersItem(new Server().url("old"))
				.paths(new Paths().addPathItem("/a", new PathItem().get(matched).post(otherTag)));

		customiser.customise(api);

		assertThat(api.getServers()).extracting(Server::getUrl).containsExactly("http://localhost:8080/ctx");
		assertThat(matched.getRequestBody().getContent().get("application/json").getExamples()).containsKey("req");
		assertThat(matched.getResponses()).containsKeys("200", "400");
		assertThat(otherTag.getRequestBody()).isNull();
	}

	/**
	 * Omits the default port in the URL and falls back to a default when it fails.
	 */
	@Test
	void customiserUsesPlainUrlOnDefaultPortsAndFallsBackOnErrors() {
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getScheme()).thenReturn("https");
		when(request.getServerName()).thenReturn("host");
		when(request.getServerPort()).thenReturn(443);
		when(request.getContextPath()).thenReturn("");
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(request, resolver);

		OpenAPI api = new OpenAPI().addServersItem(new Server().url("old")).paths(new Paths());
		customiser.customise(api);
		assertThat(api.getServers()).extracting(Server::getUrl).containsExactly("https://host");

		when(request.getScheme()).thenThrow(new IllegalStateException("no request"));
		OpenAPI failing = new OpenAPI().addServersItem(new Server().url("old")).paths(new Paths());
		customiser.customise(failing);
		assertThat(failing.getServers()).extracting(Server::getUrl).containsExactly("/");
	}

	/**
	 * Accepts a document that has no servers.
	 */
	@Test
	void customiserAcceptsDocumentWithoutServers() {
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getScheme()).thenReturn("http");
		when(request.getServerName()).thenReturn("host");
		when(request.getServerPort()).thenReturn(80);
		when(request.getContextPath()).thenReturn("");
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(request, mock(ResourcePatternResolver.class));
		OpenAPI api = new OpenAPI().paths(new Paths());

		customiser.customise(api);

		assertThat(api.getServers()).extracting(Server::getUrl).containsExactly("http://host");
	}

	/**
	 * Configuration with the default attributes.
	 */
	@EnableSwagger
	static class Defaults {
	}

	/**
	 * Reads the examples file named after the tag of each operation.
	 */
	@Test
	void readsTheExampleFileOfTheTag() {
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(
				requestOnPort(80), new PathMatchingResourcePatternResolver());
		customiser.setImportMetadata(AnnotationMetadata.introspect(Defaults.class));
		Operation create = new Operation().operationId("create").tags(List.of("customers"));
		Operation update = new Operation().operationId("update").tags(List.of("customers"));
		Operation unknown = new Operation().operationId("other").tags(List.of("customers"));
		Operation otherTag = new Operation().operationId("create").tags(List.of("billing"));

		customiser.customise(new OpenAPI().paths(new Paths().addPathItem("/a",
				new PathItem().get(create).post(update).put(unknown).delete(otherTag))));

		assertThat(create.getRequestBody().getContent().get("application/json").getExamples())
				.containsOnlyKeys("NEW_CUSTOMER");
		assertThat(create.getResponses()).containsOnlyKeys("201", "400", "409");
		Object created = create.getResponses().get("201").getContent().get("application/json")
				.getExamples().get("CREATED").getValue();
		assertThat(((java.util.Map<?, ?>) created).get("name")).isEqualTo("Ana Torres");
		assertThat(update.getRequestBody().getContent().get("application/json").getExamples())
				.containsOnlyKeys("NEW_DATA");
		assertThat(update.getResponses()).containsOnlyKeys("404");
		assertThat(unknown.getRequestBody()).isNull();
		assertThat(otherTag.getRequestBody()).isNull();
	}

	/**
	 * Reuses the schemas that springdoc generated for the request and the responses.
	 */
	@Test
	void reusesTheSchemasGeneratedBySpringdoc() {
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(
				requestOnPort(80), new PathMatchingResourcePatternResolver());
		customiser.setImportMetadata(AnnotationMetadata.introspect(Defaults.class));
		Schema<?> requestSchema = new Schema<>().$ref("#/components/schemas/CustomerRequest");
		Schema<?> errorSchema = new Schema<>().$ref("#/components/schemas/Error");
		Operation operation = new Operation().operationId("create").tags(List.of("customers"))
				.requestBody(new RequestBody().required(true).description("Customer to create")
						.content(new Content().addMediaType("application/json",
								new MediaType().schema(requestSchema))))
				.responses(new ApiResponses()
						.addApiResponse("400", new ApiResponse().description("Invalid data")
								.content(new Content().addMediaType("*/*", new MediaType().schema(errorSchema))))
						.addApiResponse("200", new ApiResponse().description("Stale")));

		customiser.customise(new OpenAPI().paths(new Paths().addPathItem("/a", new PathItem().get(operation))));

		RequestBody body = operation.getRequestBody();
		assertThat(body.getRequired()).isTrue();
		assertThat(body.getDescription()).isEqualTo("Customer to create");
		MediaType requestMedia = body.getContent().get("application/json");
		assertThat(requestMedia.getSchema()).isSameAs(requestSchema);
		assertThat(requestMedia.getExamples()).containsOnlyKeys("NEW_CUSTOMER");

		assertThat(operation.getResponses()).containsOnlyKeys("200", "201", "400", "409");
		assertThat(operation.getResponses().get("200").getDescription()).isEqualTo("Stale");
		ApiResponse badRequest = operation.getResponses().get("400");
		assertThat(badRequest.getDescription()).isEqualTo("Invalid data");
		assertThat(badRequest.getContent()).containsOnlyKeys("*/*");
		assertThat(badRequest.getContent().get("*/*").getSchema()).isSameAs(errorSchema);
		assertThat(badRequest.getContent().get("*/*").getExamples()).containsOnlyKeys("INVALID_DATA");

		ApiResponse created = operation.getResponses().get("201");
		assertThat(created.getDescription()).isEqualTo("Created");
		assertThat(created.getContent().get("application/json").getSchema()).isNull();
	}

	/**
	 * Builds a customiser that reads the given JSON as the examples file of the tag "tag1".
	 */
	private OpenApiCustomiserConfig customiserFor(String json) throws IOException {
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		when(resolver.getResources(anyString())).thenReturn(new Resource[] {resource("tag1.json", json)});
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(requestOnPort(80), resolver);
		customiser.setImportMetadata(AnnotationMetadata.introspect(App.class));
		return customiser;
	}

	/**
	 * Builds an operation with a 200 response that springdoc generated, with its schema.
	 */
	private Operation operationWithGeneratedOk() {
		return new Operation().operationId("op1").tags(List.of("tag1"))
				.responses(new ApiResponses().addApiResponse("200", new ApiResponse().description("Generated")
						.content(new Content().addMediaType("application/json",
								new MediaType().schema(new Schema<>().$ref("#/components/schemas/Out"))))));
	}

	/**
	 * Keeps the responses that springdoc generated unless it is told otherwise.
	 */
	@Test
	void keepsTheGeneratedResponsesByDefault() throws IOException {
		OpenApiCustomiserConfig customiser = customiserFor("""
				{"operations":[{"id":"op1","responses":[{"statusCode":400,"description":"bad","example":"x"}]}]}""");
		Operation operation = operationWithGeneratedOk();

		customiser.customise(new OpenAPI().paths(new Paths().addPathItem("/a", new PathItem().get(operation))));

		assertThat(operation.getResponses()).containsOnlyKeys("200", "400");
		assertThat(operation.getResponses().get("200").getDescription()).isEqualTo("Generated");
		assertThat(operation.getResponses().get("200").getContent().get("application/json").getSchema().get$ref())
				.isEqualTo("#/components/schemas/Out");
		assertThat(operation.getResponses().get("400").getContent().get("application/json").getExamples())
				.containsOnlyKeys("bad");
	}

	/**
	 * Replaces the generated responses when the file asks for it.
	 */
	@Test
	void replacesTheGeneratedResponsesWhenAsked() throws IOException {
		OpenApiCustomiserConfig customiser = customiserFor("""
				{"operations":[{"id":"op1","replaceResponses":true,
				  "responses":[{"statusCode":204,"description":"none","example":{}}]}]}""");
		Operation operation = operationWithGeneratedOk();

		customiser.customise(new OpenAPI().paths(new Paths().addPathItem("/a", new PathItem().get(operation))));

		assertThat(operation.getResponses()).containsOnlyKeys("204");
	}

	/**
	 * Uses the schema that the examples file names.
	 */
	@Test
	void usesTheSchemaNamedInTheFile() throws IOException {
		OpenApiCustomiserConfig customiser = customiserFor("""
				{"operations":[{"id":"op1",
				  "requests":[{"description":"r","example":{},"schema":"ErrorResponse"}],
				  "responses":[{"statusCode":400,"description":"bad","example":{},"schema":"ErrorResponse"},
				               {"statusCode":200,"description":"ok","example":{}, "schema":"Missing"}]}]}""");
		Operation operation = operationWithGeneratedOk();
		OpenAPI api = new OpenAPI().paths(new Paths().addPathItem("/a", new PathItem().get(operation)))
				.components(new io.swagger.v3.oas.models.Components().addSchemas("ErrorResponse", new Schema<>()));

		customiser.customise(api);

		assertThat(operation.getResponses().get("400").getContent().get("application/json").getSchema().get$ref())
				.isEqualTo("#/components/schemas/ErrorResponse");
		assertThat(operation.getRequestBody().getContent().get("application/json").getSchema().get$ref())
				.isEqualTo("#/components/schemas/ErrorResponse");
		assertThat(operation.getResponses().get("200").getContent().get("application/json").getSchema().get$ref())
				.isEqualTo("#/components/schemas/Out");
	}

	/**
	 * Gives a provider of the exception handler, with or without offset in the timestamp, or with none when the argument is null.
	 */
	private org.springframework.beans.factory.ObjectProvider<io.github.programming0026.juniverse.common.exception
			.GlobalExceptionHandler> handlerProvider(boolean[] withOffset) {
		org.springframework.beans.factory.support.StaticListableBeanFactory factory =
				new org.springframework.beans.factory.support.StaticListableBeanFactory();
		if (withOffset != null) {
			factory.addBean("handler", new io.github.programming0026.juniverse.common.exception
					.GlobalExceptionHandler(java.time.ZoneId.of("UTC"), withOffset[0]));
		}
		return factory.getBeanProvider(io.github.programming0026.juniverse.common.exception.GlobalExceptionHandler.class);
	}

	/** Examples file with the statuses 200, 400, 404 and 500, and a schema of its own for the 500. */
	private static final String ERROR_EXAMPLES = """
			{"operations":[{"id":"op1","responses":[
			  {"statusCode":200,"description":"ok","example":"fine"},
			  {"statusCode":400,"description":"bad","example":"nope"},
			  {"statusCode":500,"description":"boom","example":"boom","schema":"Own"},
			  {"statusCode":404,"description":"none","example":"none"}]}]}""";

	/**
	 * Adds the error schema when the exceptions are enabled.
	 */
	@Test
	void documentsTheErrorsOfTheLibraryWhenTheExceptionsAreEnabled() throws IOException {
		SwaggerConfig config = new SwaggerConfig();
		config.setEnvironment(new MockEnvironment().withProperty("doc.title", "My API"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		when(resolver.getResources(anyString())).thenReturn(new Resource[] {resource("tag1.json", ERROR_EXAMPLES)});
		OpenApiCustomiserConfig customiser =
				config.openApiCustomiser(requestOnPort(80), resolver, handlerProvider(new boolean[] {true}));
		Operation operation = new Operation().operationId("op1").tags(List.of("tag1"))
				.responses(new ApiResponses().addApiResponse("404", new ApiResponse().content(new Content()
						.addMediaType("application/json", new MediaType().schema(new Schema<>().$ref("#/components/schemas/Mine"))))));
		OpenAPI api = new OpenAPI().paths(new Paths().addPathItem("/a", new PathItem().get(operation)))
				.components(new io.swagger.v3.oas.models.Components().addSchemas("Own", new Schema<>()));

		customiser.customise(api);

		String error = "#/components/schemas/" + ErrorResponseSchema.NAME;
		assertThat(api.getComponents().getSchemas()).containsKeys(ErrorResponseSchema.NAME, "Own");
		assertThat(schemaOf(operation, "400").get$ref()).isEqualTo(error);
		assertThat(schemaOf(operation, "500").get$ref()).isEqualTo("#/components/schemas/Own");
		assertThat(schemaOf(operation, "404").get$ref()).isEqualTo("#/components/schemas/Mine");
		assertThat(schemaOf(operation, "200")).isNull();
		Schema<?> registered = api.getComponents().getSchemas().get(ErrorResponseSchema.NAME);
		assertThat(((Schema<?>) registered.getProperties().get("timestamp")).getFormat()).isEqualTo("date-time");
	}

	/**
	 * Does not give the date-time format to a timestamp without offset.
	 */
	@Test
	void theErrorSchemaOfALocalTimestampHasNoDateTimeFormat() {
		SwaggerConfig config = new SwaggerConfig();
		config.setEnvironment(new MockEnvironment().withProperty("doc.title", "My API"));
		config.setImportMetadata(AnnotationMetadata.introspect(App.class));
		OpenApiCustomiserConfig customiser = config.openApiCustomiser(
				requestOnPort(80), mock(ResourcePatternResolver.class), handlerProvider(new boolean[] {false}));
		OpenAPI api = new OpenAPI();

		customiser.customise(api);

		Schema<?> registered = api.getComponents().getSchemas().get(ErrorResponseSchema.NAME);
		assertThat(((Schema<?>) registered.getProperties().get("timestamp")).getFormat()).isNull();
	}

	/**
	 * Does not add the error schema when the exceptions are not enabled.
	 */
	@Test
	void doesNotAddTheErrorSchemaWhenTheExceptionsAreNotEnabled() throws IOException {
		OpenApiCustomiserConfig customiser = customiserFor(ERROR_EXAMPLES);
		Operation operation = new Operation().operationId("op1").tags(List.of("tag1"));
		OpenAPI api = new OpenAPI().paths(new Paths().addPathItem("/a", new PathItem().get(operation)));

		customiser.customise(api);

		assertThat(api.getComponents()).isNull();
		assertThat(schemaOf(operation, "400")).isNull();
	}

	/**
	 * Keeps an error schema that the document already has with the same name.
	 */
	@Test
	void keepsAnErrorSchemaWithTheSameNameThatTheDocumentAlreadyHas() {
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(requestOnPort(80),
				mock(ResourcePatternResolver.class), null, ErrorResponseSchema.create(true));
		Schema<?> mine = new Schema<>().description("mine");
		OpenAPI api = new OpenAPI().components(new io.swagger.v3.oas.models.Components()
				.addSchemas(ErrorResponseSchema.NAME, mine));

		customiser.customise(api);

		assertThat(api.getComponents().getSchemas().get(ErrorResponseSchema.NAME)).isSameAs(mine);
	}

	/**
	 * Gives the schema of the JSON content of a response, or null when the response has no content.
	 */
	private Schema<?> schemaOf(Operation operation, String status) {
		ApiResponse response = operation.getResponses().get(status);
		return response.getContent() == null ? null : response.getContent().get("application/json").getSchema();
	}

	/**
	 * Groups the responses of the same status and tolerates operations without request.
	 */
	@Test
	void groupsResponsesWithTheSameStatusAndToleratesMissingRequests() throws IOException {
		String json = """
				{"operations":[{"id":"op1","responses":[
				  {"statusCode":400,"description":"A","example":"a"},
				  {"statusCode":400,"description":"B","example":"b"}]}]}""";
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		when(resolver.getResources(anyString())).thenReturn(new Resource[] {resource("tag1.json", json)});
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(requestOnPort(80), resolver);
		customiser.setImportMetadata(AnnotationMetadata.introspect(App.class));
		Operation operation = new Operation().operationId("op1").tags(List.of("tag1"));

		customiser.customise(new OpenAPI().paths(new Paths().addPathItem("/a", new PathItem().get(operation))));

		assertThat(operation.getRequestBody()).isNull();
		assertThat(operation.getResponses()).containsOnlyKeys("400");
		assertThat(operation.getResponses().get("400").getContent().get("application/json").getExamples())
				.containsOnlyKeys("A", "B");
	}

	/**
	 * Skips the invalid files and the documents that have no paths.
	 */
	@Test
	void skipsInvalidFilesAndDocumentsWithoutPaths() throws IOException {
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		when(resolver.getResources(anyString())).thenReturn(new Resource[] {
				resource("tag1.json", "{not json"), resource("tag2.json", "{}"), resource(null, "{}")});
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(requestOnPort(80), resolver);
		customiser.setImportMetadata(AnnotationMetadata.introspect(App.class));
		Operation broken = new Operation().operationId("op1").tags(List.of("tag1"));
		Operation empty = new Operation().operationId("op1").tags(List.of("tag2"));

		customiser.customise(new OpenAPI());
		customiser.customise(new OpenAPI().paths(new Paths().addPathItem("/a",
				new PathItem().get(broken).post(empty))));

		assertThat(broken.getRequestBody()).isNull();
		assertThat(empty.getRequestBody()).isNull();
	}

	/**
	 * Builds a mock of a request that comes to the given port.
	 */
	private HttpServletRequest requestOnPort(int port) {
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getServerPort()).thenReturn(port);
		return request;
	}

	/**
	 * Skips the operations that have no tags.
	 */
	@Test
	void operationsWithoutTagsAreSkipped() throws IOException {
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getServerPort()).thenReturn(80);
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(request, resolver);
		customiser.setImportMetadata(AnnotationMetadata.introspect(App.class));
		Operation withoutTags = new Operation().operationId("op1");
		Operation emptyTags = new Operation().operationId("op1").tags(List.of());

		customiser.customise(new OpenAPI().addServersItem(new Server()).paths(new Paths()
				.addPathItem("/a", new PathItem().get(withoutTags).post(emptyTags))));

		assertThat(withoutTags.getRequestBody()).isNull();
		assertThat(emptyTags.getRequestBody()).isNull();
	}

	/**
	 * Adds no examples when the files cannot be loaded.
	 */
	@Test
	void loadErrorsYieldNoExamples() throws IOException {
		ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
		when(resolver.getResources(anyString())).thenThrow(new IOException("disk"));
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getServerPort()).thenReturn(80);
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(request, resolver);
		customiser.setImportMetadata(AnnotationMetadata.introspect(App.class));
		Operation operation = new Operation().operationId("op1").tags(List.of("tag1"));

		customiser.customise(new OpenAPI().addServersItem(new Server())
				.paths(new Paths().addPathItem("/a", new PathItem().get(operation))));

		assertThat(operation.getRequestBody()).isNull();
	}

	/**
	 * Reads the attributes of the annotation.
	 */
	@Test
	void importMetadataReadsAnnotation() {
		OpenApiCustomiserConfig customiser = new OpenApiCustomiserConfig(
				mock(HttpServletRequest.class), mock(ResourcePatternResolver.class));
		customiser.setImportMetadata(AnnotationMetadata.introspect(App.class));
		AnnotationAttributes attributes = (AnnotationAttributes) ReflectionTestUtils.getField(customiser, "attributes");
		assertThat(attributes.getString("title")).isEqualTo("${doc.title}");
		assertThat(attributes.getString("folderName")).isEqualTo("swagger");
	}

	/**
	 * Reads the examples file into records.
	 */
	@Test
	void exampleFilesAreReadIntoRecords() {
		SwaggerExamples examples = new tools.jackson.databind.ObjectMapper().readValue("""
				{"operations":[{"id":"op","replaceResponses":true,
				  "requests":[{"description":"r","example":{"a":1},"schema":"Req"}],
				  "responses":[{"statusCode":400,"description":"bad","example":"x"}],
				  "unknown":1}]}""", SwaggerExamples.class);

		SwaggerOperation operation = examples.operations().getFirst();
		assertThat(operation.id()).isEqualTo("op");
		assertThat(operation.replaceResponses()).isTrue();
		assertThat(operation.requests().getFirst().schema()).isEqualTo("Req");
		assertThat(operation.requests().getFirst().example()).isEqualTo(java.util.Map.of("a", 1));
		assertThat(operation.responses().getFirst().statusCode()).isEqualTo(400);
		assertThat(operation.responses().getFirst().schema()).isNull();
		assertThat(new SwaggerOperation("x", null, null, null).replaceResponses()).isNull();
	}
}
