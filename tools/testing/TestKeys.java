import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.util.Base64;

/**
 * Generates ephemeral RSA fixture files only; normal software startup never creates keys.
 *
 * <p>With an existing private fixture directory, run {@code java --source 21
 * tools/testing/TestKeys.java /path/to/private-fixture}. The command creates private.pem and
 * public.pem with 0600 permissions and refuses existing file paths. These synthetic keys are not
 * for deployed software.
 */
class TestKeys {
    /**
     * Creates a new 2048-bit RSA pair and writes the two protected fixture PEM files.
     *
     * @param args one existing fixture-directory path
     * @throws Exception if key generation or exclusive file creation fails
     */
    public static void main(String[] args) throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        write(
                Path.of(args[0]).resolve("private.pem"),
                "PRIVATE KEY",
                pair.getPrivate().getEncoded());
        write(Path.of(args[0]).resolve("public.pem"), "PUBLIC KEY", pair.getPublic().getEncoded());
    }

    /**
     * Exclusively creates a 0600 PEM file with a 64-character Base64 line width; it does not
     * overwrite an existing key or prepare the parent directory.
     */
    private static void write(Path path, String kind, byte[] data) throws Exception {
        Files.createFile(
                path,
                PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        Files.writeString(
                path,
                "-----BEGIN "
                        + kind
                        + "-----\n"
                        + Base64.getMimeEncoder(64, new byte[] {10}).encodeToString(data)
                        + "\n-----END "
                        + kind
                        + "-----\n");
    }
}
