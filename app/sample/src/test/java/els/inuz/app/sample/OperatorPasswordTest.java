package els.inuz.app.sample;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;

/** Tests the private operator-password file reader with synthetic data only. */
class OperatorPasswordTest {
    /** JUnit-owned fixture directory for temporary password files. */
    @TempDir Path directory;

    /**
     * Creates/replaces the fixture password input and applies owner-only read/write permissions.
     */
    Path file(String value) throws Exception {
        Path path = directory.resolve("owner");
        Files.writeString(path, value);
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
        return path;
    }

    /**
     * Confirms a terminal CRLF is removed without losing significant password spaces, and a value
     * without a line ending is preserved.
     */
    @Test
    void lineEndingsAreRemovedButPasswordSpacesArePreserved() throws Exception {
        assertEquals(
                "valid password ", SampleApplication.operatorPassword(file("valid password \r\n")));
        assertEquals(
                "valid password ", SampleApplication.operatorPassword(file("valid password ")));
    }

    /** Requires multiline input and group/other-readable secret files to be rejected. */
    @Test
    void multipleLinesAndUnsafePermissionsAreRefused() throws Exception {
        assertThrows(
                els.inuz.tools.runtime.error.RuntimeFailure.class,
                () -> SampleApplication.operatorPassword(file("first line\nsecond line")));
        Path path = file("valid password");
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-r--r--"));
        assertThrows(java.io.IOException.class, () -> SampleApplication.operatorPassword(path));
    }
}
