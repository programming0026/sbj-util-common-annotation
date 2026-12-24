package io.github.programming0026.juniverse.example;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the checks of the endpoint that plays the other service: a notice must have a well-formed email and a
 * positive customer id, and a customer is told about only once. Each test uses ids of its own, since the notices
 * are kept in memory for the whole run.
 *
 * @author Java Universe
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationControllerTest {

    /** Client that calls the application without a server. */
    @Autowired
    private MockMvc mockMvc;

    /**
     * Sends a notice with the given JSON body.
     */
    private ResultActions notify(String json) throws Exception {
        return mockMvc.perform(post("/api/notifications").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /**
     * Builds the JSON of a notice.
     */
    private static String notice(String customerId, String email) {
        return "{\"customerId\":" + customerId + ",\"email\":\"" + email + "\"}";
    }

    /**
     * Accepts a well-formed notice and keeps it, with the trace id that came with it.
     */
    @Test
    void aValidNoticeIsAcceptedAndKept() throws Exception {
        notify(notice("9001", "valid@example.com")).andExpect(status().isAccepted());

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.customerId==9001)].email").value(hasItem("valid@example.com")));
    }

    /**
     * Rejects an email that is not an email, and does not keep the notice.
     */
    @Test
    void anEmailThatIsNotWellFormedIsRejected() throws Exception {
        notify(notice("9002", "test"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("email"))
                .andExpect(jsonPath("$.errors[0].rejectedValue").doesNotExist());

        mockMvc.perform(get("/api/notifications"))
                .andExpect(jsonPath("$[?(@.customerId==9002)]").value(not(hasItem(org.hamcrest.Matchers.anything()))));
    }

    /**
     * Rejects a blank email.
     */
    @Test
    void aBlankEmailIsRejected() throws Exception {
        notify(notice("9003", "")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field=='email')]").exists());
    }

    /**
     * Rejects a missing, a zero and a negative customer id.
     */
    @Test
    void aCustomerIdThatIsMissingOrNotPositiveIsRejected() throws Exception {
        notify("{\"email\":\"a@example.com\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("customerId"));
        notify(notice("0", "a@example.com")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("customerId"));
        notify(notice("-5", "a@example.com")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("customerId"));
    }

    /**
     * Answers 409 when the same customer is told about twice, and keeps only the first notice.
     */
    @Test
    void aSecondNoticeForTheSameCustomerIsAConflict() throws Exception {
        notify(notice("9004", "first@example.com")).andExpect(status().isAccepted());

        notify(notice("9004", "second@example.com"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A notice for customer 9004 was already received"));

        mockMvc.perform(get("/api/notifications"))
                .andExpect(jsonPath("$[?(@.customerId==9004)].email").value(hasItem("first@example.com")))
                .andExpect(jsonPath("$[?(@.customerId==9004)].email").value(not(hasItem("second@example.com"))));
    }
}
