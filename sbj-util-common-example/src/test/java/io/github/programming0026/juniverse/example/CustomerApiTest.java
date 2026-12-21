package io.github.programming0026.juniverse.example;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Calls the API and checks what every annotation of the library adds to it.
 *
 * @author Java Universe
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerApiTest {

    /** JSON of a customer, with its name, email and tax id. */
    private static final String BODY =
            """
            {"name":"%s","email":"%s","taxId":"%s"}
            """;

    /** Client that calls the application without a server. */
    @Autowired
    private MockMvc mockMvc;

    /** Title of the API, as the configuration gives it. */
    @Value("${swagger.title}")
    private String title;

    /**
     * Builds the JSON of a customer with the given name and email.
     */
    private String customer(String name, String email) {
        return BODY.formatted(name, email, "TOAA800101ABC");
    }

    /**
     * Creates a customer through the API and gives back its id.
     */
    private long create(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                .content(customer("Ana", email))).andExpect(status().isCreated()).andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    /**
     * Creates, reads, updates, lists and deletes a customer, and checks that it is gone afterwards.
     */
    @Test
    void crudFlow() throws Exception {
        long id = create("crud@example.com");

        mockMvc.perform(get("/api/customers/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("crud@example.com"));
        mockMvc.perform(put("/api/customers/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(customer("Ana Ruiz", "crud@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Ruiz"));
        mockMvc.perform(get("/api/customers")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mockMvc.perform(delete("/api/customers/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/customers/" + id)).andExpect(status().isNotFound());
    }

    /**
     * Returns the trace id of the client when it is safe, and replaces it with a generated one when it is not.
     */
    @Test
    void traceIdIsReturnedAndRespectedWhenItIsSafe() throws Exception {
        mockMvc.perform(get("/api/customers").header("X-Trace-Id", "my-trace-1"))
                .andExpect(header().string("X-Trace-Id", "my-trace-1"));
        MvcResult unsafe = mockMvc.perform(get("/api/customers").header("X-Trace-Id", "not safe!"))
                .andReturn();
        assertThat(unsafe.getResponse().getHeader("X-Trace-Id")).isNotEqualTo("not safe!").hasSize(36);
    }

    /**
     * Answers the errors with the problem detail format of the library, with the trace id of the request.
     */
    @Test
    void errorsHaveTheFormatOfTheLibrary() throws Exception {
        mockMvc.perform(get("/api/customers/9999").header("X-Trace-Id", "t-404"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Customer 9999 not found"))
                .andExpect(jsonPath("$.path").value("/api/customers/9999"))
                .andExpect(jsonPath("$.trace").value("t-404"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    /**
     * Answers 400 with one error for each invalid field.
     */
    @Test
    void invalidDataIsAnsweredWithTheListOfErrors() throws Exception {
        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("", "not-an-email", "x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3));
    }

    /**
     * Answers 409 when the email is already used, whatever its case.
     */
    @Test
    void duplicatedEmailIsAConflict() throws Exception {
        create("dup@example.com");
        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content(customer("Other", "DUP@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A customer with that email already exists"));
    }

    /**
     * Imports a list of lines: the good ones are created, and each bad one comes back with its position and its
     * reason, without making the request fail.
     */
    @Test
    void importCreatesTheGoodLinesAndReportsTheOthers() throws Exception {
        String body = """
                {"lines":["Ana Import,import-ana@example.com,TOAA800101ABC","","Luis,luis-import@example.com",
                          "Eva,import-ana@example.com,TOAA800101ABC"]}
                """;

        mockMvc.perform(post("/api/customers/import").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created.length()").value(1))
                .andExpect(jsonPath("$.created[0].email").value("import-ana@example.com"))
                .andExpect(jsonPath("$.created[0].taxId").value("TOAA800101ABC"))
                .andExpect(jsonPath("$.rejected.length()").value(3))
                .andExpect(jsonPath("$.rejected[0].number").value(2))
                .andExpect(jsonPath("$.rejected[0].reason").value("The line is empty"))
                .andExpect(jsonPath("$.rejected[1].reason")
                        .value("Expected 3 fields (name,email,taxId) but found 2"))
                .andExpect(jsonPath("$.rejected[2].reason").value("A customer with that email already exists"));
    }

    /**
     * Answers 400 when the request has no lines at all, since that is a mistake of the caller and not of a line.
     */
    @Test
    void importWithoutLinesIsABadRequest() throws Exception {
        mockMvc.perform(post("/api/customers/import").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/customers/import").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[]}"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Publishes the time of the methods marked with {@code @Benchmark} as the metric {@code sbj.benchmark}, which
     * the metrics endpoint of Actuator shows by class and method.
     */
    @Test
    void theBenchmarkTimesArePublishedAsMetrics() throws Exception {
        create("metrics@example.com");

        mockMvc.perform(get("/actuator/metrics/sbj.benchmark").param("tag", "method:create"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("sbj.benchmark"))
                .andExpect(jsonPath("$.measurements[?(@.statistic=='COUNT')].value").value(
                        org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.greaterThan(0.0))));
    }

    /**
     * Builds the OpenAPI document with the responses and the error schema of the examples file.
     */
    @Test
    void theOpenApiDocumentHasTheExamplesOfTheFile() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value(title))
                .andExpect(jsonPath("$.paths['/api/customers'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/customers'].post.responses['400']"
                        + ".content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ServiceErrorResponse"))
                .andExpect(jsonPath("$.paths['/api/customers/import'].post.requestBody.content['application/json']"
                        + ".examples.TWO_LINES").exists())
                .andExpect(jsonPath("$.paths['/api/customers/import'].post.responses['200'].content"
                        + "['*/*'].examples.IMPORTED_WITH_REJECTED_LINES").exists())
                .andExpect(jsonPath("$.components.schemas.ServiceErrorResponse").exists());
    }

    /**
     * Does not write the tax id, the token, the key or the authorization header in the logs.
     */
    @Test
    void sensitiveDataDoesNotReachTheLogs() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger("io.github.programming0026.juniverse.common.reqres");
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
        try {
            mockMvc.perform(post("/api/customers?access_token=abc123").contentType(MediaType.APPLICATION_JSON)
                    .header("X-Example-Key", "secret-key")
                    .header("Authorization", "Bearer abc-bearer")
                    .content(customer("Masked", "masked@example.com"))).andExpect(status().isCreated());

            List<String> messages = await().atMost(Duration.ofSeconds(5)).ignoreExceptions()
                    .until(() -> List.copyOf(logs.list).stream().map(ILoggingEvent::getFormattedMessage).toList(),
                            found -> found.stream().anyMatch(m -> m.startsWith("RESPONSE")));
            assertThat(messages).anyMatch(m -> m.startsWith("REQUEST"));
            assertThat(String.join("\n", messages))
                    .doesNotContain("TOAA800101ABC", "abc123", "secret-key", "abc-bearer")
                    .contains("masked@example.com");
        } finally {
            logger.detachAppender(logs);
        }
    }
}
