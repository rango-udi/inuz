package els.inuz.app.sample;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;

class OperatorPasswordTest {
    @TempDir Path directory;

    Path file(String value) throws Exception {
        Path path = directory.resolve("owner");
        Files.writeString(path, value);
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
        return path;
    }

    @Test
    void lineEndingsAreRemovedButPasswordSpacesArePreserved() throws Exception {
        assertEquals(
                "valid password ", SampleApplication.operatorPassword(file("valid password \r\n")));
        assertEquals(
                "valid password ", SampleApplication.operatorPassword(file("valid password ")));
    }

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
