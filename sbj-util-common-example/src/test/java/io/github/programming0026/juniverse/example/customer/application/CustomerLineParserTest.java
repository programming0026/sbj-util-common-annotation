package io.github.programming0026.juniverse.example.customer.application;

import io.github.programming0026.juniverse.common.pattern.Result;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the rules of a line of the import. Each rule gives its error as text, and only the first rule that the
 * line breaks is reported.
 *
 * @author Java Universe
 */
class CustomerLineParserTest {

    /**
     * Reads a good line and trims the spaces around each field.
     */
    @Test
    void aGoodLineBecomesACommand() {
        Result<CustomerCommand, String> result = CustomerLineParser.parse(" Ana Torres , ana@example.com , TOAA800101ABC ");

        assertThat(result).isEqualTo(Result.success(new CustomerCommand("Ana Torres", "ana@example.com", "TOAA800101ABC")));
    }

    /**
     * Rejects a null, an empty and a blank line the same way.
     */
    @Test
    void anEmptyLineIsRejected() {
        assertThat(CustomerLineParser.parse(null).getError()).isEqualTo("The line is empty");
        assertThat(CustomerLineParser.parse("").getError()).isEqualTo("The line is empty");
        assertThat(CustomerLineParser.parse("   ").getError()).isEqualTo("The line is empty");
    }

    /**
     * Counts the fields, also when one is empty.
     */
    @Test
    void theNumberOfFieldsIsChecked() {
        assertThat(CustomerLineParser.parse("Ana,ana@example.com").getError())
                .isEqualTo("Expected 3 fields (name,email,taxId) but found 2");
        assertThat(CustomerLineParser.parse("Ana,ana@example.com,TOAA800101ABC,extra").getError())
                .isEqualTo("Expected 3 fields (name,email,taxId) but found 4");
        assertThat(CustomerLineParser.parse(",ana@example.com,TOAA800101ABC").getError()).isEqualTo("The name is empty");
    }

    /**
     * Checks the shape of the email.
     */
    @Test
    void theEmailIsChecked() {
        for (String email : new String[] {"ana", "@example.com", "ana@", "ana@@example.com", "ana@example", "ana@example."}) {
            assertThat(CustomerLineParser.parse("Ana," + email + ",TOAA800101ABC").getError())
                    .as(email).isEqualTo("The email is not valid: " + email);
        }
    }

    /**
     * Checks the tax id, which has 8 to 13 uppercase letters or digits.
     */
    @Test
    void theTaxIdIsChecked() {
        for (String taxId : new String[] {"SHORT", "lowercase123", "TOAA800101ABC1234", "TOAA 80010"}) {
            assertThat(CustomerLineParser.parse("Ana,ana@example.com," + taxId).getError())
                    .as(taxId).isEqualTo("The tax id must have 8 to 13 uppercase letters or digits");
        }
    }

    /**
     * Reports the first rule that is broken when several are, in the order of the fields.
     */
    @Test
    void onlyTheFirstBrokenRuleIsReported() {
        assertThat(CustomerLineParser.parse(",bad,bad").getError()).isEqualTo("The name is empty");
        assertThat(CustomerLineParser.parse("Ana,bad,bad").getError()).isEqualTo("The email is not valid: bad");
    }
}
