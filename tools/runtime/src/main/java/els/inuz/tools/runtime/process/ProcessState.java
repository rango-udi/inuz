package els.inuz.tools.runtime.process;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/**
 * Text-serialized process ownership record; PID alone never authorizes signalling another process.
 *
 * <p>Read with the selected project settings, then call verified before using a ProcessHandle.
 * Verification checks live PID, start instant, user and command identity, and treats Linux zombies
 * as stopped. The recorded artifact digest is metadata for the caller; verified does not rehash the
 * JAR.
 *
 * @param pid the operating-system process ID
 * @param started the exact process start instant used to detect PID reuse
 * @param project the configured project name that owns this state file
 * @param commandIdentity the expected invocation argument: an app/operation nonce or the collector
 *     settings path
 * @param artifactSha256 the associated JAR digest, or a hyphen when no artifact is recorded
 */
public record ProcessState(
        long pid, Instant started, String project, String commandIdentity, String artifactSha256) {
    /**
     * Creates a record without an associated artifact digest.
     *
     * @param pid the observed process ID
     * @param started the observed process start instant
     * @param project the owning project name
     * @param commandIdentity the invocation identity argument
     */
    public ProcessState(long pid, Instant started, String project, String commandIdentity) {
        this(pid, started, project, commandIdentity, "-");
    }

    /**
     * Copies the record with a digest of the selected artifact; it does not mutate the existing
     * record.
     *
     * @param artifact the readable JAR snapshot
     * @return a record carrying the file digest
     * @throws IOException if the artifact cannot be read
     */
    public ProcessState withArtifact(Path artifact) throws IOException {
        return new ProcessState(pid, started, project, commandIdentity, digest(artifact));
    }

    /**
     * Streams a file through JDK SHA-256 without loading the whole JAR into memory.
     *
     * @param artifact the readable artifact path
     * @return its lower-case hexadecimal digest
     * @throws IOException if the file cannot be read
     */
    public static String digest(Path artifact) throws IOException {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            try (var input = Files.newInputStream(artifact)) {
                byte[] bytes = new byte[8192];
                int length;
                while ((length = input.read(bytes)) != -1) digest.update(bytes, 0, length);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Captures identity metadata from a just-created child process.
     *
     * @param process the managed process just started by the caller
     * @param settings the selected owning project
     * @param identity the expected invocation argument used for later verification
     * @return the new process record, without an artifact digest
     */
    public static ProcessState of(Process process, Settings settings, String identity) {
        return new ProcessState(
                process.pid(),
                process.toHandle().info().startInstant().orElseThrow(),
                settings.get("INUZ_PROJECT_NAME"),
                identity);
    }

    /**
     * Writes the five-line runtime format using the protected-file utility; the caller coordinates
     * lifecycle locking.
     *
     * @param file the owned state-file path
     * @throws IOException if the state file cannot be written
     */
    public void save(Path file) throws IOException {
        PrivateFiles.write(
                file,
                pid
                        + "\n"
                        + started
                        + "\n"
                        + project
                        + "\n"
                        + commandIdentity
                        + "\n"
                        + artifactSha256
                        + "\n");
    }

    /**
     * Loads and checks an owned five-line state file without signalling any process.
     *
     * @param file the expected non-symlink state path
     * @param settings the selected project against which ownership is checked
     * @return the parsed record, or empty when the file does not exist
     * @throws IOException if the file cannot be read
     * @throws RuntimeFailure if the stored shape or project identity is invalid
     */
    public static Optional<ProcessState> read(Path file, Settings settings) throws IOException {
        PrivateFiles.noLinks(file);
        if (!Files.exists(file)) return Optional.empty();
        try {
            List<String> rows = Files.readAllLines(file);
            if (rows.size() != 5
                    || !rows.get(2).equals(settings.get("INUZ_PROJECT_NAME"))
                    || !rows.get(4).matches("-|[a-f0-9]{64}")) throw new IllegalArgumentException();
            return Optional.of(
                    new ProcessState(
                            Long.parseLong(rows.get(0)),
                            Instant.parse(rows.get(1)),
                            rows.get(2),
                            rows.get(3),
                            rows.get(4)));
        } catch (RuntimeException e) {
            throw new RuntimeFailure("INUZ-CLI-E0004", 5, "");
        }
    }

    /**
     * Obtains a handle only after verifying that a live process still matches the recorded
     * invocation.
     *
     * @return the matching live handle, or empty for an absent/dead/zombie process
     * @throws RuntimeFailure if a live PID belongs to a different or unverifiable invocation
     */
    public Optional<ProcessHandle> verified() {
        var handle = ProcessHandle.of(pid).filter(ProcessHandle::isAlive);
        if (handle.isEmpty()) return Optional.empty();
        var info = handle.get().info();
        if (info.startInstant().filter(started::equals).isPresent()) {
            Path stat = Path.of("/proc", Long.toString(pid), "stat");
            try {
                if (Files.exists(stat)) {
                    String status = Files.readString(stat);
                    if (status.substring(status.lastIndexOf(')') + 1).trim().startsWith("Z "))
                        return Optional.empty();
                }
            } catch (IOException ignored) {
                /* Continue with the portable identity checks. */
            }
        }
        boolean same =
                info.startInstant().filter(started::equals).isPresent()
                        && info.arguments()
                                .map(args -> Arrays.asList(args).contains(commandIdentity))
                                .orElse(false)
                        && info.user().map(System.getProperty("user.name")::equals).orElse(false);
        if (!same) throw new RuntimeFailure("INUZ-CLI-E0004", 5, "");
        return handle;
    }
}
