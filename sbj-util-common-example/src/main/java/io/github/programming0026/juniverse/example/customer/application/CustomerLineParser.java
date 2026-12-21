package io.github.programming0026.juniverse.example.customer.application;

import io.github.programming0026.juniverse.common.pattern.Result;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;

/**
 * Reads a line of the import, {@code name,email,taxId}, and checks it. The errors are texts and not
 * exceptions, so a bad line is an ordinary value: {@link Result} carries the first rule that the line breaks,
 * and the next rules do not run.
 *
 * @author Java Universe
 */
public final class CustomerLineParser {

    /**
     * Not meant to be created.
     */
    private CustomerLineParser() {
    }

    /**
     * Checks the line and turns it into a command.
     *
     * @param line the line, which may be null or empty
     * @return the command, or the first rule that the line breaks
     */
    public static Result<CustomerCommand, String> parse(String line) {
        return Result.<String, String>success(line == null ? "" : line.trim())
                .filter(text -> !text.isEmpty(), text -> "The line is empty")
                .map(text -> text.split(",", -1))
                .filter(parts -> parts.length == 3,
                        parts -> "Expected 3 fields (name,email,taxId) but found " + parts.length)
                .map(parts -> new CustomerCommand(parts[0].trim(), parts[1].trim(), parts[2].trim()))
                .filter(command -> !command.name().isEmpty(), command -> "The name is empty")
                .filter(command -> isEmail(command.email()), command -> "The email is not valid: " + command.email())
                .filter(command -> command.taxId().matches("[A-Z0-9]{8,13}"),
                        command -> "The tax id must have 8 to 13 uppercase letters or digits");
    }

    /**
     * A simple check of the email: one {@code @}, with text before it and a dot after it.
     *
     * @param email the email
     * @return true if it looks like an email
     */
    private static boolean isEmail(String email) {
        int at = email.indexOf('@');
        return at > 0 && at == email.lastIndexOf('@') && email.indexOf('.', at) > at + 1
                && !email.endsWith(".") && email.indexOf(' ') < 0;
    }
}
