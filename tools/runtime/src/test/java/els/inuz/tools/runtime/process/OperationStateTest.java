package els.inuz.tools.runtime.process;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

class OperationStateTest {
    @TempDir Path directory;

    @Test
    void activeDataOperationAndUnverifiedPidAreNeverStoppedByApplicationLifecycle()
            throws Exception {
        Path root = Path.of(System.getProperty("inuz.test.root"));
        Path template = root.resolve("inuz.settings.template");
        Path file = directory.resolve("inuz.settings");
        Settings.generate(file, template, false);
        Settings settings = Settings.load(file, template, Map.of());
        PrivateFiles.directory(settings.path("INUZ_RUNTIME_DIR"));
        String identity = "-Dinuz.operationId=" + UUID.randomUUID();
        Process child = new ProcessBuilder("sh", "-c", "sleep 30; :", identity).start();
        try {
            ProcessState state = ProcessState.of(child, settings, identity);
            Path record = settings.path("INUZ_RUNTIME_DIR").resolve("operation.process");
            state.save(record);
            NativeDriver driver = new NativeDriver(root, settings);
            assertEquals(
                    "INUZ-CLI-E0013",
                    assertThrows(RuntimeFailure.class, () -> driver.stop(1, false, false)).code());
            assertTrue(child.isAlive());
            new ProcessState(state.pid(), state.started(), state.project(), "wrong-identity")
                    .save(record);
            assertEquals(
                    "INUZ-CLI-E0004",
                    assertThrows(RuntimeFailure.class, () -> driver.stop(1, false, false)).code());
            assertTrue(child.isAlive());
        } finally {
            child.descendants().forEach(ProcessHandle::destroy);
            child.destroy();
            assertTrue(child.waitFor(5, TimeUnit.SECONDS));
        }
    }
}
