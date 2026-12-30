package els.inuz.tools.runtime.logging;

import els.inuz.tools.runtime.configuration.Settings;

import java.time.Instant;
import java.util.*;

/**
 * Producer-side immutable event with one flat source/severity tag.
 *
 * <pre>{@code
 * LogEvent example = LogEvent.create("cli", "tools.cli", "WARN", "", "Example warning");
 * String tag = example.tag(); // "[CLI-WARN]"
 * }</pre>
 *
 * <p>Owner names are stable log categories, not Java package paths. Constructing an event does not
 * persist it or redact its message; use the collector transport for producer writes. Supply
 * non-null components even where the constructor does not explicitly check them.
 *
 * @param id the 1–64 character event identity retained when retrying the same delivery
 * @param timestamp the producer occurrence instant
 * @param source one controlled source key, such as cli, backend or logging
 * @param owner the registered module/log category, such as tools.cli or platform.iam
 * @param severity exactly INFO, WARN or ERROR
 * @param code the diagnostic identifier, or an empty string for an uncoded event
 * @param message the non-null producer text; redaction happens at the collector
 */
public record LogEvent(
        String id,
        Instant timestamp,
        String source,
        String owner,
        String severity,
        String code,
        String message) {
    /**
     * The controlled source-to-tag prefix map; it does not define a parent/child severity
     * hierarchy.
     */
    private static final Map<String, String> SOURCES =
            Map.of(
                    "backend",
                    "",
                    "cli",
                    "CLI",
                    "docker",
                    "DOCKER",
                    "gradle",
                    "GRADLE",
                    "dependencies",
                    "GRADLE-DEPENDENCIES",
                    "settings",
                    "SETTINGS",
                    "logging",
                    "LOGGING");

    /**
     * Validates header syntax and source/owner association; the caller still supplies a non-null
     * timestamp and message.
     *
     * @param id the retry-stable event ID, matching the record component contract
     * @param timestamp the producer occurrence instant; must not be null
     * @param source the controlled event source
     * @param owner the log category associated with the source
     * @param severity the exact INFO, WARN or ERROR name
     * @param code the diagnostic ID or an empty string
     * @param message the producer message; must not be null
     * @throws IllegalArgumentException if a header or source/owner combination is invalid
     */
    public LogEvent {
        if (!SOURCES.containsKey(source)
                || !Set.of("INFO", "WARN", "ERROR").contains(severity)
                || !owner.matches("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+")
                || !id.matches("[a-zA-Z0-9-]{1,64}")
                || !(code.isEmpty() || code.matches("INUZ-[A-Z]+-[EW][0-9]{4}"))) {
            throw new IllegalArgumentException("Invalid event header");
        }
        if (!source.equals("backend") && !owner.equals("tools." + source))
            throw new IllegalArgumentException("Invalid source owner");
        if (source.equals("backend")
                && !owner.startsWith("platform.")
                && !owner.startsWith("feature."))
            throw new IllegalArgumentException("Invalid backend owner");
    }

    /**
     * Combines the controlled source and severity into exactly one display tag.
     *
     * @return a flat tag such as INFO, ERR, CLI-WARN or GRADLE-DEPENDENCIES-ERR, enclosed in
     *     brackets
     */
    public String tag() {
        String prefix = SOURCES.get(source);
        return "["
                + (prefix.isEmpty()
                        ? (severity.equals("ERROR") ? "ERR" : severity)
                        : prefix
                                + (severity.equals("INFO")
                                        ? ""
                                        : severity.equals("ERROR") ? "-ERR" : "-WARN"))
                + "]";
    }

    /**
     * Creates an event with a fresh UUID and current producer instant. Retain the returned event
     * when retrying delivery.
     *
     * @param source the controlled source key
     * @param owner the matching stable log owner, not a Java class name
     * @param severity INFO, WARN or ERROR
     * @param code the registered diagnostic or an empty string
     * @param message the producer message; do not deliberately include credentials
     * @return the new unpersisted event
     */
    public static LogEvent create(
            String source, String owner, String severity, String code, String message) {
        return new LogEvent(
                UUID.randomUUID().toString(),
                Instant.now(),
                source,
                owner,
                severity,
                code,
                message);
    }

    /**
     * Escapes JSON string delimiters and control characters without adding enclosing quotes.
     *
     * @param value the non-null string content
     * @return the escaped JSON string content
     */
    public static String escape(String value) {
        StringBuilder result = new StringBuilder();
        for (char c : value.toCharArray()) {
            switch (c) {
                case '\\' -> result.append("\\\\");
                case '"' -> result.append("\\\"");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (c < 32 || c == 127) result.append(String.format("\\u%04x", (int) c));
                    else result.append(c);
                }
            }
        }
        return result.toString();
    }

    /**
     * Formats one newline-terminated JSONL or text record using collector observation time and
     * already sanitized content.
     *
     * @param settings the selected format and zone settings
     * @param runId the writer run identifier
     * @param observed the collector's observation instant
     * @param safeMessage the message already redacted/truncated by the writer
     * @param truncated whether content was shortened to satisfy the byte cap
     * @return the formatted record including newline; this method does not write a file
     */
    public String encoded(
            Settings settings,
            String runId,
            Instant observed,
            String safeMessage,
            boolean truncated) {
        String zone = settings.log(owner, "TIME_ZONE");
        if (settings.get("INUZ_LOG_FORMAT").equals("text")) {
            return observed
                    + " "
                    + tag()
                    + " eventId="
                    + id
                    + " runId="
                    + runId
                    + " package="
                    + owner
                    + " severity="
                    + severity
                    + " code="
                    + code
                    + " timestamp="
                    + timestamp
                    + " zone="
                    + zone
                    + " truncated="
                    + truncated
                    + " message=\""
                    + escape(safeMessage)
                    + "\"\n";
        }
        return "{\"timestamp\":\""
                + timestamp
                + "\",\"observedAt\":\""
                + observed
                + "\",\"tag\":\""
                + tag()
                + "\",\"severity\":\""
                + severity
                + "\",\"package\":\""
                + owner
                + "\",\"code\":\""
                + code
                + "\",\"eventId\":\""
                + id
                + "\",\"runId\":\""
                + runId
                + "\",\"zone\":\""
                + zone
                + "\",\"truncated\":"
                + truncated
                + ",\"message\":\""
                + escape(safeMessage)
                + "\"}\n";
    }
}
