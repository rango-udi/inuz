package els.inuz.tools.runtime.logging;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.configuration.Settings;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Uses a real local Unix-domain socket and one fixture writer to verify acknowledgement and bounded
 * duplicate handling.
 */
class LogTransportTest {
    /** JUnit-owned private settings/socket/log root. */
    @TempDir Path directory;

    /**
     * Starts a fixture collector, sends repeated and concurrent events, and checks persisted output
     * rather than treating a successful socket write as sufficient.
     */
    @Test
    void actualSocketAcknowledgesPersistenceAndDeduplicatesConcurrentProducers() throws Exception {
        Path template = Path.of(System.getProperty("inuz.test.root"), "inuz.settings.template");
        Path file = directory.resolve("inuz.settings");
        Files.writeString(
                file,
                Files.readString(template)
                        .replace(
                                "INUZ_LOG_CONSOLE_ENABLED=true", "INUZ_LOG_CONSOLE_ENABLED=false"));
        Files.setPosixFilePermissions(
                file, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        Settings settings = Settings.load(file, template, Map.of());
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread collector =
                new Thread(
                        () -> {
                            try {
                                LogTransport.collect(settings);
                            } catch (Throwable e) {
                                if (!Thread.currentThread().isInterrupted()) error.set(e);
                            }
                        });
        collector.start();
        try {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (!Files.exists(LogTransport.socket(settings))
                    && collector.isAlive()
                    && System.nanoTime() < deadline) Thread.sleep(10);
            assertTrue(Files.exists(LogTransport.socket(settings)));
            var repeated =
                    LogEvent.create(
                            "cli",
                            "tools.cli",
                            "INFO",
                            "",
                            "Same event retried after acknowledgement.");
            LogTransport.sendRequired(settings, repeated);
            LogTransport.sendRequired(settings, repeated);
            try (var pool = Executors.newFixedThreadPool(4)) {
                List<Callable<Void>> calls = new ArrayList<>();
                for (int i = 0; i < 20; i++)
                    calls.add(
                            () -> {
                                LogTransport.sendRequired(
                                        settings,
                                        LogEvent.create(
                                                "backend",
                                                "platform.core",
                                                "INFO",
                                                "",
                                                "Concurrent event."));
                                return null;
                            });
                for (var future : pool.invokeAll(calls)) future.get();
            }
            List<String> lines = new ArrayList<>();
            try (var files = Files.walk(settings.path("INUZ_LOG_ROOT"))) {
                for (Path log : files.filter(p -> p.toString().endsWith(".log")).toList())
                    lines.addAll(Files.readAllLines(log));
            }
            assertEquals(21, lines.size());
            assertEquals(1, lines.stream().filter(line -> line.contains(repeated.id())).count());
        } finally {
            collector.interrupt();
            collector.join(3000);
        }
        assertFalse(collector.isAlive());
        assertNull(error.get());
    }
}
