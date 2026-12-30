package els.inuz.platform.iam.config;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.application.IdentityOptions;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.time.Instant;
import java.util.*;

class TokenConfigurationTest {
    @TempDir Path directory;
    IdentityOptions options;
    TokenConfiguration config = new TokenConfiguration();

    @BeforeEach
    void keys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        write("private.pem", "PRIVATE KEY", pair.getPrivate().getEncoded());
        write("public.pem", "PUBLIC KEY", pair.getPublic().getEncoded());
        options =
                new IdentityOptions(
                        "urn:test",
                        "test-api",
                        "test",
                        directory.resolve("private.pem").toString(),
                        directory.resolve("public.pem").toString(),
                        900,
                        600,
                        12,
                        72,
                        10,
                        false,
                        "multi",
                        "");
    }

    void write(String name, String kind, byte[] data) throws Exception {
        Path file = directory.resolve(name);
        Files.writeString(
                file,
                "-----BEGIN "
                        + kind
                        + "-----\n"
                        + Base64.getMimeEncoder().encodeToString(data)
                        + "\n-----END "
                        + kind
                        + "-----\n");
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
    }

    String issue(String issuer, String audience, long expiry, String use) {
        var keys = config.signingKeys(options);
        var claims =
                JwtClaimsSet.builder()
                        .issuer(issuer)
                        .audience(List.of(audience))
                        .subject(UUID.randomUUID().toString())
                        .issuedAt(Instant.now().minusSeconds(10))
                        .expiresAt(Instant.now().plusSeconds(expiry))
                        .claim("token_use", use)
                        .claim("tenant_id", "test-tenant")
                        .claim("sid", UUID.randomUUID().toString())
                        .build();
        return config.jwtEncoder(keys, options)
                .encode(
                        JwtEncoderParameters.from(
                                JwsHeader.with(SignatureAlgorithm.RS256).keyId("test").build(),
                                claims))
                .getTokenValue();
    }

    @Test
    void issuerAudienceExpiryAndTokenPurposeAreValidated() {
        var decoder = config.jwtDecoder(config.signingKeys(options), options);
        assertNotNull(decoder.decode(issue("urn:test", "test-api", 60, "access")));
        assertThrows(
                JwtException.class,
                () -> decoder.decode(issue("urn:other", "test-api", 60, "access")));
        assertThrows(
                JwtException.class, () -> decoder.decode(issue("urn:test", "other", 60, "access")));
        assertThrows(
                JwtException.class,
                () -> decoder.decode(issue("urn:test", "test-api", -1, "access")));
        assertThrows(
                JwtException.class, () -> decoder.decode(issue("urn:test", "test-api", 60, "id")));
    }

    @Test
    void unsafeKeyPermissionsAreRefused() throws Exception {
        Files.setPosixFilePermissions(
                directory.resolve("private.pem"), PosixFilePermissions.fromString("rw-r--r--"));
        assertThrows(BusinessException.class, () -> config.signingKeys(options));
    }

    @Test
    void mismatchedKeysAreRefused() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        write("public.pem", "PUBLIC KEY", generator.generateKeyPair().getPublic().getEncoded());
        assertThrows(BusinessException.class, () -> config.signingKeys(options));
    }

    @Test
    void missingRequiredClaimsAreRejected() {
        var keys = config.signingKeys(options);
        var decoder = config.jwtDecoder(keys, options);
        for (String missing : List.of("sub", "sid", "tenant_id", "exp")) {
            var claims =
                    JwtClaimsSet.builder()
                            .issuer("urn:test")
                            .audience(List.of("test-api"))
                            .subject(UUID.randomUUID().toString())
                            .expiresAt(Instant.now().plusSeconds(60))
                            .claim("tenant_id", "test-tenant")
                            .claim("sid", UUID.randomUUID().toString())
                            .claim("token_use", "access")
                            .claims(values -> values.remove(missing))
                            .build();
            String token =
                    config.jwtEncoder(keys, options)
                            .encode(
                                    JwtEncoderParameters.from(
                                            JwsHeader.with(SignatureAlgorithm.RS256)
                                                    .keyId("test")
                                                    .build(),
                                            claims))
                            .getTokenValue();
            assertThrows(JwtException.class, () -> decoder.decode(token));
        }
    }
}
