package els.inuz.tools.runtime.filesystem;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;

/** POSIX runtime files: reject symlink ancestors before creating or writing resources. */
public final class PrivateFiles {
    private PrivateFiles() {}

    public static void noLinks(Path path) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        for (Path part = absolute; part != null; part = part.getParent()) {
            if (Files.isSymbolicLink(part)) throw new IOException("Symbolic link resource refused");
        }
    }

    public static void directory(Path path) throws IOException {
        noLinks(path);
        if (!Files.exists(path))
            Files.createDirectories(
                    path,
                    PosixFilePermissions.asFileAttribute(
                            PosixFilePermissions.fromString("rwx------")));
        if (!Files.isDirectory(path)
                || !Files.getOwner(path)
                        .equals(Files.getOwner(Path.of(System.getProperty("user.home"))))) {
            throw new IOException("Directory ownership mismatch");
        }
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rwx------"));
    }

    public static void write(Path path, String text) throws IOException {
        noLinks(path);
        if (Files.exists(path)) {
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Not a regular file");
            Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
        }
        Files.writeString(
                path,
                text,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE);
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
    }

    public static void secret(Path path) throws IOException {
        noLinks(path);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Missing protected file");
        var permissions = Files.getPosixFilePermissions(path);
        if (permissions.stream()
                .anyMatch(p -> p.name().startsWith("GROUP_") || p.name().startsWith("OTHERS_"))) {
            throw new IOException("Secret permissions are too broad");
        }
    }
}
