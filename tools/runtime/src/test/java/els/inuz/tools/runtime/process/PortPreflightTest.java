package els.inuz.tools.runtime.process;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.*;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Map;

/**
 * Uses local ephemeral sockets to verify restart-friendly listener checks without choosing a fixed
 * deployment port.
 */
class PortPreflightTest {
    /** JUnit-owned settings directory for the selected ephemeral API listener. */
    @TempDir Path directory;

    /**
     * Rejects an active listener, then closes an accepted connection and requires a server-style
     * rebind to pass despite TCP TIME_WAIT.
     */
    @Test
    void liveListenersAreRejectedButAClosedConnectionDoesNotPreventRestart() throws Exception {
        Settings settings;
        try (var server = new ServerSocket()) {
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress("127.0.0.1", 0));
            Path template = Path.of(System.getProperty("inuz.test.root"), "inuz.settings.template");
            Path file = directory.resolve("inuz.settings");
            Files.writeString(
                    file,
                    Files.readString(template)
                            .replace(
                                    "INUZ_API_PORT=18720",
                                    "INUZ_API_PORT=" + server.getLocalPort()));
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
            settings = Settings.load(file, template, Map.of());
            var driver = new NativeDriver(Path.of(System.getProperty("inuz.test.root")), settings);
            assertEquals(
                    "INUZ-CLI-E0005", assertThrows(RuntimeFailure.class, driver::ports).code());
            try (var client = new Socket("127.0.0.1", server.getLocalPort())) {
                client.setSoTimeout(1000);
                server.accept().close();
                assertEquals(-1, client.getInputStream().read());
            }
        }
        new NativeDriver(Path.of(System.getProperty("inuz.test.root")), settings).ports();
    }
}
