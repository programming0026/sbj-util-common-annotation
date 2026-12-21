package io.github.programming0026.juniverse.common.swagger;

import io.github.programming0026.juniverse.common.autoconfigure.EnableSwagger;
import io.github.programming0026.juniverse.common.util.Constants;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.servers.Server;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.ImportAware;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.util.function.SingletonSupplier;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Customises the OpenAPI document of springdoc: removes the servers and adds the request and response examples
 * read from JSON files.
 *
 * @author Java Universe
 */
public class OpenApiCustomiserConfig implements OpenApiCustomizer, ImportAware {
	/** The logger. */
	private static final Logger LOG = LoggerFactory.getLogger(OpenApiCustomiserConfig.class);


	/** The media type that receives the examples when the operation has none. */
	private static final String JSON = "application/json";
	/**
	 * The request.
	 */
	private final HttpServletRequest request;

	/**
	 * The attributes.
	 */
	private AnnotationAttributes attributes;

	/** Resolver used to locate example resources. */
	private final ResourcePatternResolver resolver;

	/** Schema of the errors of the library, or null when the exceptions are not enabled. */
	private final Schema<?> errorSchema;

	/** Mapper used to read the example definitions. */
	private final ObjectMapper objectMapper = new ObjectMapper();

	/**
	 * Instantiates a new customiser. The attributes are set later through
	 * {@link #setImportMetadata(AnnotationMetadata)}.
	 *
	 * @param request the current request
	 * @param resolver the resolver used to locate the example files
	 */
	public OpenApiCustomiserConfig(HttpServletRequest request, ResourcePatternResolver resolver) {
		this(request, resolver, null, null);
	}

	/**
	 * Instantiates a new customiser with already resolved attributes.
	 *
	 * @param request the current request
	 * @param resolver the resolver used to locate the example files
	 * @param attributes the attributes of the {@code EnableSwagger} annotation
	 */
	public OpenApiCustomiserConfig(HttpServletRequest request, ResourcePatternResolver resolver,
			AnnotationAttributes attributes) {
		this(request, resolver, attributes, null);
	}

	/**
	 * Instantiates a new customiser that also documents the errors of the library.
	 *
	 * @param request the current request
	 * @param resolver the resolver used to locate the example files
	 * @param attributes the attributes of the {@code EnableSwagger} annotation
	 * @param errorSchema the schema of the error body, or null if the exceptions are not enabled. When present
	 *        it is added to the components and used by the error responses (status 400 or higher) without schema
	 */
	public OpenApiCustomiserConfig(HttpServletRequest request, ResourcePatternResolver resolver,
			AnnotationAttributes attributes, Schema<?> errorSchema) {
		this.request = request;
		this.resolver = resolver;
		this.attributes = attributes;
		this.errorSchema = errorSchema;
	}

	/**
	 * Customise.
	 *
	 * @param openApi the open api
	 */
	@Override
	public void customise(OpenAPI openApi) {
		if (!Objects.isNull(openApi.getServers()) && !openApi.getServers().isEmpty()) {
			openApi.getServers().clear();
		}
		openApi.addServersItem(new Server().url(getUrl(this.request)));
		registerErrorSchema(openApi);
		if (openApi.getPaths() == null) {
			return;
		}
		Set<String> schemaNames = schemaNames(openApi);
		Supplier<Map<String, Resource>> templates = SingletonSupplier.of(this::findTemplatesByTag);
		Map<String, Optional<SwaggerExamples>> loaded = new HashMap<>();
		openApi.getPaths().values().forEach(pathItem -> {
			pathItem.readOperations().forEach(operation -> {
				Optional<SwaggerExamples> example = loadData(operation.getTags(), templates, loaded);
				if (example.isPresent()) {
					LOG.debug("Id: {}-{}", operation.getTags(), operation.getOperationId());
					assignExamples(operation, example.get(), schemaNames);
				}
			});
		});

	}

	/**
	 * Adds the schema of the errors to the components, unless the document already has a schema with that name.
	 *
	 * @param openApi the open api
	 */
	private void registerErrorSchema(OpenAPI openApi) {
		if (errorSchema == null) {
			return;
		}
		if (openApi.getComponents() == null) {
			openApi.setComponents(new Components());
		}
		Components components = openApi.getComponents();
		if (components.getSchemas() == null || !components.getSchemas().containsKey(ErrorResponseSchema.NAME)) {
			components.addSchemas(ErrorResponseSchema.NAME, errorSchema);
		}
	}

	/**
	 * Names of the schemas registered in the components of the document.
	 *
	 * @param openApi the open api
	 * @return the schema names
	 */
	private Set<String> schemaNames(OpenAPI openApi) {
		if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
			return Set.of();
		}
		return Set.copyOf(openApi.getComponents().getSchemas().keySet());
	}

	/**
	 * Gets the url.
	 *
	 * @param request the request
	 * @return the url
	 */
	private String getUrl(HttpServletRequest request) {
		try {
			String scheme = request.getScheme();
			String serverName = request.getServerName();
			int serverPort = request.getServerPort();
			String contextPath = request.getContextPath();
			return (serverPort == Constants.PORT_HTTP || serverPort == Constants.PORT_HTTPS)
					? String.format("%s://%s%s", scheme, serverName, contextPath)
					: String.format("%s://%s:%d%s", scheme, serverName, serverPort, contextPath);
		} catch (Exception ex) {
			LOG.error("Error Url: {}", ex.getMessage());
			return Constants.SWAGGER_PATH_DEFAULT;
		}
	}

	/**
	 * Finds the example files of the configured folder. Each file is named after the tag it
	 * documents, for example {@code logger.json} holds the examples of the tag {@code logger}.
	 *
	 * @return the files by tag name
	 */
	private Map<String, Resource> findTemplatesByTag() {
		Map<String, Resource> templates = new HashMap<>();
		try {
			for (Resource resource : findTemplates(attributes.getString("folderName"))) {
				String filename = resource.getFilename();
				if (filename != null) {
					templates.put(StringUtils.stripFilenameExtension(filename), resource);
				}
			}
		} catch (IOException ex) {
			LOG.error("Error reading the swagger examples: {}", ex.getMessage());
		}
		return templates;
	}

	/**
	 * Loads the examples of the first tag of an operation. Each file is read only once.
	 *
	 * @param tags the tags of the operation
	 * @param templates the example files by tag name, searched the first time one is needed
	 * @param loaded the files that were already read
	 * @return the examples, or empty if the operation has no tag or no file
	 */
	private Optional<SwaggerExamples> loadData(List<String> tags, Supplier<Map<String, Resource>> templates,
			Map<String, Optional<SwaggerExamples>> loaded) {
		if (tags == null || tags.isEmpty()) {
			return Optional.empty();
		}
		String tagName = tags.getFirst();
		Resource template = templates.get().get(tagName);
		if (template == null) {
			return Optional.empty();
		}
		return loaded.computeIfAbsent(tagName, name -> loadResponseExamplesFromJson(template));
	}

	/**
	 * Reads an example file. A file that cannot be read or parsed is skipped.
	 *
	 * @param resource the file
	 * @return the examples, or empty if the file is not valid
	 */
	private Optional<SwaggerExamples> loadResponseExamplesFromJson(Resource resource) {
		try (InputStream input = resource.getInputStream()) {
			return Optional.ofNullable(objectMapper.readValue(input, SwaggerExamples.class));
		} catch (IOException | JacksonException ex) {
			LOG.error("Invalid swagger examples file {}: {}", resource.getFilename(), ex.getMessage());
			return Optional.empty();
		}
	}

	/**
	 * Assigns the request and response examples of the operation that matches by id.
	 * Responses that share a status code are grouped as several examples of the same response.
	 *
	 * @param operation the operation
	 * @param examplesForOperation the examples read from the file
	 * @param schemaNames the names of the schemas available in the document
	 */
	private void assignExamples(Operation operation, SwaggerExamples examplesForOperation,
			Set<String> schemaNames) {
		if (examplesForOperation.operations() == null) {
			return;
		}
		examplesForOperation.operations().stream()
				.filter(op -> op.id() != null
						&& op.id().equalsIgnoreCase(operation.getOperationId()))
				.forEach(op -> {
					assignRequestExamples(operation, op.requests(), schemaNames);
					assignResponseExamples(operation, op.responses(),
							Boolean.TRUE.equals(op.replaceResponses()), schemaNames);
				});
	}

	/**
	 * Assigns the request examples to the request body that springdoc generated, so the real schema,
	 * description and required flag are kept. The request body is left untouched when there are no examples.
	 *
	 * @param operation the operation
	 * @param requests the request examples
	 * @param schemaNames the names of the schemas available in the document
	 */
	private void assignRequestExamples(Operation operation, List<SwaggerExample> requests,
			Set<String> schemaNames) {
		if (requests == null || requests.isEmpty()) {
			return;
		}
		RequestBody body = operation.getRequestBody();
		if (body == null) {
			body = new RequestBody();
			operation.setRequestBody(body);
		}
		if (body.getContent() == null) {
			body.setContent(new Content());
		}
		MediaType mediaType = mediaTypeFor(body.getContent());
		mediaType.setExamples(toExamples(requests));
		applySchema(mediaType, requests, schemaNames);
	}

	/**
	 * Assigns the response examples. By default the responses that springdoc generated are kept and the ones
	 * of the file are added to them: a status that springdoc already generated receives the examples and keeps
	 * its real schema and headers, and a status that it did not generate is created. With
	 * {@code replaceResponses} only the statuses of the file remain. The responses are left untouched when
	 * there are no examples.
	 *
	 * @param operation the operation
	 * @param responses the response examples
	 * @param replaceResponses true to drop the generated responses that are not in the file
	 * @param schemaNames the names of the schemas available in the document
	 */
	private void assignResponseExamples(Operation operation, List<SwaggerExample> responses,
			boolean replaceResponses, Set<String> schemaNames) {
		if (responses == null || responses.isEmpty()) {
			return;
		}
		ApiResponses generated = operation.getResponses();
		ApiResponses result = !replaceResponses && generated != null ? generated : new ApiResponses();
		responses.stream()
				.filter(res -> res.statusCode() != null)
				.collect(Collectors.groupingBy(res -> String.valueOf(res.statusCode()),
						LinkedHashMap::new, Collectors.toList()))
				.forEach((status, examples) -> {
					ApiResponse existing = generated != null ? generated.get(status) : null;
					ApiResponse apiResponse = existing != null
							? existing
							: newResponse(examples.getFirst().statusCode());
					if (apiResponse.getContent() == null) {
						apiResponse.setContent(new Content());
					}
					MediaType mediaType = mediaTypeFor(apiResponse.getContent());
					mediaType.setExamples(toExamples(examples));
					applySchema(mediaType, examples, schemaNames);
					int statusCode = examples.getFirst().statusCode();
					if (errorSchema != null && mediaType.getSchema() == null
							&& statusCode >= HttpStatus.BAD_REQUEST.value()) {
						mediaType.setSchema(schemaRef(ErrorResponseSchema.NAME));
					}
					result.addApiResponse(status, apiResponse);
				});
		operation.setResponses(result);
	}

	/**
	 * A reference to a schema of the components.
	 *
	 * @param name the name of the schema
	 * @return the reference
	 */
	private Schema<?> schemaRef(String name) {
		return new Schema<>().$ref("#/components/schemas/" + name);
	}

	/**
	 * Sets the schema named by the first entry that has one. A name that is not among the schemas of the
	 * document is ignored with a warning, and the schema that springdoc generated is kept.
	 *
	 * @param mediaType the media type that receives the schema
	 * @param entries the entries of the file
	 * @param schemaNames the names of the schemas available in the document
	 */
	private void applySchema(MediaType mediaType, List<SwaggerExample> entries, Set<String> schemaNames) {
		entries.stream()
				.map(SwaggerExample::schema)
				.filter(StringUtils::hasText)
				.findFirst()
				.ifPresent(name -> {
					if (!schemaNames.contains(name)) {
						LOG.warn("Schema '{}' is not in the OpenAPI components, ignored", name);
						return;
					}
					mediaType.setSchema(schemaRef(name));
				});
	}

	/**
	 * Creates a response for a status that springdoc did not generate.
	 *
	 * @param statusCode the HTTP status code
	 * @return the response, without schema
	 */
	private ApiResponse newResponse(int statusCode) {
		HttpStatus status = HttpStatus.resolve(statusCode);
		return new ApiResponse().description(status != null ? status.getReasonPhrase() : "Default description");
	}

	/**
	 * Finds the media type that receives the examples: JSON if present, otherwise the first one,
	 * otherwise a new JSON one.
	 *
	 * @param content the content
	 * @return the media type
	 */
	private MediaType mediaTypeFor(Content content) {
		String name = content.containsKey(JSON) ? JSON : content.keySet().stream().findFirst().orElse(JSON);
		return content.computeIfAbsent(name, key -> new MediaType());
	}

	/**
	 * Converts the entries of a file to OpenAPI examples, by description.
	 *
	 * @param sources the entries
	 * @return the examples
	 */
	private Map<String, Example> toExamples(List<SwaggerExample> sources) {
		Map<String, Example> examples = new LinkedHashMap<>();
		sources.forEach(source -> examples.put(source.description(), toExample(source)));
		return examples;
	}

	/**
	 * Converts a file entry to an OpenAPI example.
	 *
	 * @param source the entry
	 * @return the example
	 */
	private Example toExample(SwaggerExample source) {
		Example example = new Example();
		example.setValue(source.example());
		example.setDescription(source.description());
		return example;
	}

	/**
	 * Finds the example files of a folder.
	 *
	 * @param folder the folder in the classpath
	 * @return the files
	 * @throws IOException if the folder cannot be read
	 */
	public Resource[] findTemplates(String folder) throws IOException {
		return resolver.getResources("classpath*:" + folder + "/*.json");
	}

	/**
	 * Sets the import metadata.
	 *
	 * @param importMetadata the new import metadata
	 */
	@Override
	public void setImportMetadata(AnnotationMetadata importMetadata) {
		this.attributes = AnnotationAttributes.fromMap(
				importMetadata.getAnnotationAttributes(EnableSwagger.class.getName(), false));
	}
}
