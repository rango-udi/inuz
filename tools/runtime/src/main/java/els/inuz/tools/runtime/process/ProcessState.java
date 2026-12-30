package els.inuz.tools.runtime.process;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** PID plus start instant and command identity; a recycled PID is never signalled. */
public record ProcessState(
        long pid, Instant started, String project, String commandIdentity, String artifactSha256) {
    public ProcessState(long pid, Instant started, String project, String commandIdentity) {
        this(pid, started, project, commandIdentity, "-");
    }

    public ProcessState withArtifact(Path artifact) throws IOException {
        return new ProcessState(pid, started, project, commandIdentity, digest(artifact));
    }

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

    public static ProcessState of(Process process, Settings settings, String identity) {
        return new ProcessState(
                process.pid(),
                process.toHandle().info().startInstant().orElseThrow(),
                settings.get("INUZ_PROJECT_NAME"),
                identity);
    }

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
