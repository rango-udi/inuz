import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.util.Base64;

/** Generates ephemeral fixture keys only; never used by normal application startup. */
class TestKeys {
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
