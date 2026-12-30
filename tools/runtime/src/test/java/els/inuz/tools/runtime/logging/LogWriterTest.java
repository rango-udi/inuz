package els.inuz.tools.runtime.logging;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.time.*;
import java.util.*;

/**
 * Exercises owned file retention, encoding and redaction using isolated logs and synthetic secret
 * values.
 */
class LogWriterTest {
    /** JUnit-owned private root; no user log directory is used. */
    @TempDir Path directory;

    /**
     * Loads the current template with controlled fixture paths and selected logging-policy
     * overrides.
     */
    Settings settings(String changes) throws Exception {
        Path template = Path.of(System.getProperty("inuz.test.root"), "inuz.settings.template");
        String text =
                Files.readString(template)
                        .replace("INUZ_LOG_CONSOLE_ENABLED=true", "INUZ_LOG_CONSOLE_ENABLED=false");
        for (String line : changes.split("\n"))
            if (!line.isBlank())
                text =
                        text.replaceAll(
                                "(?m)^" + line.substring(0, line.indexOf('=')) + "=.*$", line);
        Path file = directory.resolve("inuz.settings");
        Files.writeString(file, text);
        Files.setPosixFilePermissions(
                file, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        return Settings.load(file, template, Map.of());
    }

    /**
     * Returns recognized fixture log files for assertions without treating unrelated files as owned
     * segments.
     */
    List<Path> logs() throws Exception {
        try (var files = Files.walk(directory)) {
            return files.filter(p -> p.toString().endsWith(".log")).toList();
        }
    }

    /**
     * Writes a fixture event and verifies redaction, JSON escaping and the single selected
     * source/severity tag.
     */
    @Test
    void eventsAreRedactedEscapedAndHaveOneFlatTag() throws Exception {
        Settings settings = settings("INUZ_DB_PASSWORD=synthetic-secret");
        try (var writer = new LogWriter(settings)) {
            writer.write(
                    LogEvent.create(
                            "cli",
                            "tools.cli",
                            "ERROR",
                            "INUZ-CLI-E0001",
                            "password=hidden synthetic-secret\nforged [INFO]"));
        }
        String line = Files.readString(logs().getFirst());
        assertFalse(line.contains("synthetic-secret"));
        assertFalse(line.contains("hidden"));
        assertEquals(1, line.lines().count());
        assertTrue(line.contains("\"tag\":\"[CLI-ERR]\""));
        assertTrue(line.contains("\\nforged"));
    }

    /**
     * Forces rotation with one-file retention, checking owned budgets and leaving unrelated files
     * intact.
     */
    @Test
    void oneFileRetentionRotatesWithinTheHardCapAndPreservesUnownedFiles() throws Exception {
        Settings settings =
                settings(
                        "INUZ_LOG_MAX_FILE_BYTES=1048576\n"
                                + "INUZ_LOG_MAX_TOTAL_BYTES=1048576\n"
                                + "INUZ_LOG_MAX_FILES_PER_STREAM=1");
        Path foreign = settings.path("INUZ_LOG_ROOT").resolve("foreign.log");
        Files.createDirectories(foreign.getParent());
        Files.writeString(foreign, "keep");
        try (var writer = new LogWriter(settings)) {
            for (int i = 0; i < 200; i++)
                writer.write(LogEvent.create("cli", "tools.cli", "INFO", "", "x".repeat(12000)));
        }
        assertEquals("keep", Files.readString(foreign));
        assertEquals(2, logs().size());
        for (Path path : logs()) assertTrue(Files.size(path) <= 1048576);
    }

    /**
     * Requires oversized multibyte text to be shortened while keeping required event headers and
     * valid encoded content.
     */
    @Test
    void eventTruncationPreservesHeaderAndUtf8() throws Exception {
        Settings settings = settings("INUZ_LOG_MAX_EVENT_BYTES=1024");
        try (var writer = new LogWriter(settings)) {
            writer.write(
                    LogEvent.create(
                            "backend",
                            "platform.core",
                            "ERROR",
                            "INUZ-CORE-E9999",
                            "Đ🙂".repeat(5000)));
        }
        byte[] bytes = Files.readAllBytes(logs().getFirst());
        assertTrue(bytes.length <= 1024);
        String line =
                java.nio.charset.StandardCharsets.UTF_8
                        .newDecoder()
                        .decode(java.nio.ByteBuffer.wrap(bytes))
                        .toString();
        assertTrue(line.contains("\"truncated\":true"));
        assertTrue(line.contains("INUZ-CORE-E9999"));
    }

    /**
     * Holds one writer lock and requires a competing writer to fail instead of sharing output
     * ownership.
     */
    @Test
    void aSecondWriterCannotTakeOwnership() throws Exception {
        Settings settings = settings("");
        try (var first = new LogWriter(settings)) {
            assertEquals(
                    "INUZ-LOGGING-E0005",
                    assertThrows(RuntimeFailure.class, () -> new LogWriter(settings)).code());
        }
    }

    /**
     * Checks that each supported source/severity combination maps to an unambiguous flat display
     * tag.
     */
    @Test
    void allSourceSeverityPairsHaveDistinctTags() {
        Set<String> tags = new HashSet<>();
        for (String source :
                List.of(
                        "backend",
                        "cli",
                        "docker",
                        "gradle",
                        "dependencies",
                        "settings",
                        "logging"))
            for (String level : List.of("INFO", "WARN", "ERROR")) {
                assertTrue(
                        tags.add(
                                LogEvent.create(
                                                source,
                                                source.equals("backend")
                                                        ? "platform.core"
                                                        : "tools." + source,
                                                level,
                                                "",
                                                "")
                                        .tag()));
            }
        assertEquals(21, tags.size());
        assertThrows(
                IllegalArgumentException.class,
                () -> LogEvent.create("cli", "tools.docker", "INFO", "", ""));
    }

    /**
     * Demonstrates the difference between zone-based calendar rotation and elapsed monotonic
     * scheduling.
     */
    @Test
    void calendarDstAndElapsedMonotonicBoundariesDiffer() throws Exception {
        Settings settings = settings("INUZ_LOG_TIME_ZONE=America/New_York");
        Instant start = Instant.parse("2026-03-08T05:00:00Z");
        LogSchedule daily = new LogSchedule(settings, "", start, 0);
        assertEquals(Duration.ofHours(23), Duration.between(start, daily.next()));
        Settings elapsed =
                settings("INUZ_LOG_ROTATION_MODE=elapsed_hours\nINUZ_LOG_ROTATION_HOURS=4");
        LogSchedule schedule = new LogSchedule(elapsed, "", start, 10);
        assertFalse(schedule.expired(start.plusSeconds(99999), 11));
        assertTrue(schedule.expired(start.minusSeconds(10), Duration.ofHours(4).toNanos() + 10));
    }

    /**
     * Exhausts a stop-policy budget and requires refusal rather than deleting previously stored
     * segments.
     */
    @Test
    void stopRetentionNeverDeletesExistingSegments() throws Exception {
        Settings settings =
                settings(
                        "INUZ_LOG_MAX_FILE_BYTES=1048576\n"
                                + "INUZ_LOG_MAX_TOTAL_BYTES=1048576\n"
                                + "INUZ_LOG_MAX_FILES_PER_STREAM=1\n"
                                + "INUZ_LOG_RETENTION_MODE=stop");
        try (var writer = new LogWriter(settings)) {
            assertThrows(
                    RuntimeFailure.class,
                    () -> {
                        for (int i = 0; i < 200; i++)
                            writer.write(
                                    LogEvent.create(
                                            "cli", "tools.cli", "INFO", "", "x".repeat(12000)));
                    });
        }
        assertEquals(1, logs().size());
    }
}
