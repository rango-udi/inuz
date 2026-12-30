package els.inuz.tools.runtime.logging;

import els.inuz.tools.runtime.configuration.Settings;

import java.time.Instant;
import java.util.*;

/** Controlled source categories determine exactly one flat display tag. */
public record LogEvent(
        String id,
        Instant timestamp,
        String source,
        String owner,
        String severity,
        String code,
        String message) {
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
