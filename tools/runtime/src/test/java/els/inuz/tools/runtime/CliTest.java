package els.inuz.tools.runtime;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.process.ProcessState;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/**
 * Exercises the native CLI against isolated settings and runtime directories, never a live project
 * deployment.
 */
class CliTest {
    /** JUnit-owned private root for configuration, fake launchers and process-state fixtures. */
    @TempDir Path directory;

    /** Copies the template into the fixture and prepares the per-test command environment. */
    private Path prepare() throws Exception {
        Files.copy(
                Path.of(System.getProperty("inuz.test.root"), "inuz.settings.template"),
                directory.resolve("inuz.settings.template"));
        Files.writeString(directory.resolve("version.properties"), "inuzVersion=0.1.0.0\n");
        return directory;
    }

    /**
     * Invokes the CLI in-process with controlled arguments/environment and captures its output/exit
     * code for assertions.
     */
    private String[] command(String... args) {
        var all = new ArrayList<String>();
        all.add(directory.toString());
        all.addAll(Arrays.asList(args));
        return all.toArray(String[]::new);
    }

    /**
     * Snapshots the fixture tree before planning configuration creation and requires no new
     * filesystem entries afterward.
     */
    @Test
    void initializationDryRunHasNoFilesystemChanges() throws Exception {
        prepare();
        List<Path> before;
        try (var files = Files.walk(directory)) {
            before = files.sorted().toList();
        }
        assertEquals(0, InuzCli.execute(command("bootstrap", "--env", "--dry-run"), Map.of()));
        try (var files = Files.walk(directory)) {
            assertEquals(before, files.sorted().toList());
        }
        assertFalse(Files.exists(directory.resolve("inuz.settings")));
        assertFalse(Files.exists(directory.resolve(".inuz")));
    }

    /**
     * Creates configuration once, preserves later content and checks relative paths resolve beside
     * the selected file.
     */
    @Test
    void initializationIsIdempotentAndSettingsPathsAreRelativeToTheSelectedFile() throws Exception {
        prepare();
        assertEquals(0, InuzCli.execute(command("bootstrap", "--env"), Map.of()));
        byte[] first = Files.readAllBytes(directory.resolve("inuz.settings"));
        assertEquals(0, InuzCli.execute(command("env", "generate"), Map.of()));
        assertArrayEquals(first, Files.readAllBytes(directory.resolve("inuz.settings")));
        Settings settings =
                Settings.load(
                        directory.resolve("inuz.settings"),
                        directory.resolve("inuz.settings.template"),
                        Map.of());
        assertEquals(directory.resolve(".inuz/runtime"), settings.path("INUZ_RUNTIME_DIR"));
    }

    /**
     * Requires unsupported driver/administration selections to fail explicitly rather than report
     * successful work.
     */
    @Test
    void unsupportedDockerAndDatabaseOperationsDoNotSucceed() throws Exception {
        prepare();
        InuzCli.execute(command("env", "generate"), Map.of());
        assertEquals(
                "INUZ-DOCKER-E0001",
                assertThrows(
                                RuntimeFailure.class,
                                () -> InuzCli.execute(command("validate", "--docker"), Map.of()))
                        .code());
        assertEquals(
                "INUZ-CLI-E0003",
                assertThrows(
                                RuntimeFailure.class,
                                () -> InuzCli.execute(command("destroy", "--all"), Map.of()))
                        .code());
    }

    /**
     * Passes invalid option combinations and requires rejection before any managed state changes.
     */
    @Test
    void unknownFlagsMissingValuesAndScopeConflictsFailBeforeMutation() throws Exception {
        prepare();
        for (String[] args :
                List.of(
                        command("bootstrap", "--unknown"),
                        command("start", "--app", "--all"),
                        command("stop", "--timeout"),
                        command("env", "generate", "--db"),
                        command("help", "--unknown"))) {
            assertEquals(
                    "INUZ-CLI-E0002",
                    assertThrows(RuntimeFailure.class, () -> InuzCli.execute(args, Map.of()))
                            .code());
        }
        assertFalse(Files.exists(directory.resolve("inuz.settings")));
    }

    /**
     * Requires mismatched environment selection and absent startup secrets to prevent application
     * launch.
     */
    @Test
    void profileMismatchAndMissingCredentialsBlockStartup() throws Exception {
        prepare();
        InuzCli.execute(command("env", "generate"), Map.of());
        assertEquals(
                "INUZ-SETTINGS-E0003",
                assertThrows(
                                RuntimeFailure.class,
                                () ->
                                        InuzCli.execute(
                                                command("--profile", "prod", "config", "validate"),
                                                Map.of()))
                        .code());
        assertEquals(
                "INUZ-SETTINGS-E0004",
                assertThrows(
                                RuntimeFailure.class,
                                () -> InuzCli.execute(command("start", "--app"), Map.of()))
                        .code());
    }

    /**
     * Stores mismatched process identity metadata and requires lifecycle refusal instead of
     * signalling that PID.
     */
    @Test
    void staleProcessIdentityCannotBeUsedToSignalAnotherProcess() throws Exception {
        Process process = new ProcessBuilder("/bin/sleep", "30").start();
        try {
            var current = process.toHandle();
            var genuine =
                    new ProcessState(
                            current.pid(),
                            current.info().startInstant().orElseThrow(),
                            "test",
                            "30");
            assertTrue(genuine.verified().isPresent());
            var recycled = new ProcessState(current.pid(), Instant.EPOCH, "test", "30");
            assertEquals(
                    "INUZ-CLI-E0004",
                    assertThrows(RuntimeFailure.class, recycled::verified).code());
            assertTrue(process.isAlive());
        } finally {
            process.destroy();
            process.waitFor();
        }
    }

    /**
     * Uses an isolated fake runtime path to prove the shell entry requires the matching JDK
     * compiler.
     */
    @Test
    void shellPreflightRejectsAJavaRuntimeWithoutItsCompiler() throws Exception {
        Path jdk = directory.resolve("runtime-only");
        Files.createDirectories(jdk.resolve("bin"));
        Path javaExecutable = jdk.resolve("bin/java");
        Files.writeString(javaExecutable, "#!/bin/sh\nexit 0\n");
        Files.setPosixFilePermissions(
                javaExecutable,
                java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
        ProcessBuilder command =
                new ProcessBuilder(
                        Path.of(System.getProperty("inuz.test.root"), "inuz").toString(),
                        "version");
        command.environment().put("JAVA_HOME", jdk.toString());
        Process process = command.start();
        String error =
                new String(
                        process.getErrorStream().readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(3, process.waitFor());
        assertTrue(error.contains("INUZ-GRADLE-E0002"));
    }
}
