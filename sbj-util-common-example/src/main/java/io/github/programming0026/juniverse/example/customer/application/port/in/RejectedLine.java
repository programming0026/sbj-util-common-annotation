package io.github.programming0026.juniverse.example.customer.application.port.in;

/**
 * A line of an import that was not stored, and the reason.
 *
 * @param number the position of the line in the import, starting at 1
 * @param line the line as it came
 * @param reason why it was rejected
 * @author Java Universe
 */
public record RejectedLine(int number, String line, String reason) {
}
