package els.inuz.tools.runtime.filesystem;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;

/**
 * POSIX filesystem operations for runtime state and secret inputs.
 *
 * <p>Use directory() before writing state inside a selected private directory. Methods reject
 * symlink ancestors instead of following them. write() is not atomic publication; callers must
 * already own the target directory and coordinate concurrent state updates.
 */
public final class PrivateFiles {
    /** Prevents construction of the static POSIX file utility. */
    private PrivateFiles() {}

    /**
     * Checks the normalized target and every ancestor for symbolic links without creating anything.
     *
     * @param path the resource path to inspect
     * @throws IOException if the target or an ancestor is a symlink
     */
    public static void noLinks(Path path) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        for (Path part = absolute; part != null; part = part.getParent()) {
            if (Files.isSymbolicLink(part)) throw new IOException("Symbolic link resource refused");
        }
    }

    /**
     * Creates or prepares a private 0700 directory and requires its owner to match the user's
     * home-directory owner.
     *
     * @param path the directory to create or prepare; existing permissions may be narrowed
     * @throws IOException if the path is unsafe, not a directory, has a different owner or cannot
     *     be prepared
     */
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

    /**
     * Writes UTF-8 state to a regular non-symlink file and sets 0600 permissions. Existing content
     * is replaced, not merged.
     *
     * @param path a target inside a directory already owned and protected by the caller
     * @param text the complete new state text
     * @throws IOException if path validation, permissions or writing fails
     */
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

    /**
     * Requires an existing regular non-symlink file with no group/other permission bits. It does
     * not read, repair, parse or independently verify ownership of the secret.
     *
     * @param path the protected input file; 0600 is the usual operator-supplied mode
     * @throws IOException if the file is missing, unsafe or has group/other access
     */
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
