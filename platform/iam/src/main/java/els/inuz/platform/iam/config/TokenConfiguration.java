package els.inuz.platform.iam.config;

import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.application.IdentityOptions;
import els.inuz.platform.iam.contract.error.IamError;

import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermission;
import java.security.*;
import java.security.interfaces.*;
import java.security.spec.*;
import java.time.Duration;
import java.util.*;

/**
 * Loads protected operator-supplied RSA key files and configures the JWT signer and validator.
 *
 * <p>No key is generated at application startup. Private files use PKCS8 PEM, public files use SPKI
 * PEM; paths cannot contain symlinks and group/other permissions are refused. A library sign/verify
 * check confirms the supplied pair before tokens can be issued.
 */
@Configuration(proxyBeanMethods = false)
class TokenConfiguration {
    /**
     * Validated signing and verification material kept in application memory; never log or
     * serialize this holder.
     *
     * @param privateKey the protected RSA signing key loaded from operator files
     * @param publicKey the matching verification key
     */
    record Keys(RSAPrivateKey privateKey, RSAPublicKey publicKey) {}

    /**
     * Reads both PEM files, requires a matching RSA modulus of at least 2048 bits and verifies a
     * signed configuration challenge. Any failure becomes the safe IAM key-configuration code.
     */
    @Bean
    Keys signingKeys(IdentityOptions options) {
        try {
            var factory = KeyFactory.getInstance("RSA");
            var privateKey =
                    (RSAPrivateKey)
                            factory.generatePrivate(
                                    new PKCS8EncodedKeySpec(
                                            pem(options.privateKey(), "PRIVATE KEY")));
            var publicKey =
                    (RSAPublicKey)
                            factory.generatePublic(
                                    new X509EncodedKeySpec(pem(options.publicKey(), "PUBLIC KEY")));
            if (publicKey.getModulus().bitLength() < 2048
                    || !publicKey.getModulus().equals(privateKey.getModulus()))
                throw new IllegalArgumentException();
            byte[] challenge =
                    "Inuz signing-key configuration"
                            .getBytes(java.nio.charset.StandardCharsets.UTF_8);
            var signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(challenge);
            byte[] signed = signature.sign();
            signature.initVerify(publicKey);
            signature.update(challenge);
            if (!signature.verify(signed)) throw new IllegalArgumentException();
            return new Keys(privateKey, publicKey);
        } catch (Exception ex) {
            throw new BusinessException(IamError.KEY);
        }
    }

    /**
     * Reads at most 65,536 bytes from a regular non-symlink protected path, checks the PEM envelope
     * and returns decoded DER bytes. The method does not repair permissions or create files.
     */
    private static byte[] pem(String location, String type) throws Exception {
        Path path = Path.of(location).toAbsolutePath().normalize();
        for (Path cursor = path; cursor != null; cursor = cursor.getParent())
            if (Files.isSymbolicLink(cursor)) throw new IllegalArgumentException();
        if (!Files.isRegularFile(path) || Files.size(path) > 65536)
            throw new IllegalArgumentException();
        for (var permission : Files.getPosixFilePermissions(path))
            if (permission != PosixFilePermission.OWNER_READ
                    && permission != PosixFilePermission.OWNER_WRITE)
                throw new IllegalArgumentException();
        String text = Files.readString(path).strip();
        String begin = "-----BEGIN " + type + "-----", end = "-----END " + type + "-----";
        if (!text.startsWith(begin) || !text.endsWith(end)) throw new IllegalArgumentException();
        return Base64.getMimeDecoder()
                .decode(text.substring(begin.length(), text.length() - end.length()));
    }

    /**
     * Builds the Nimbus-backed RSA signer with the configured key ID; key material remains inside
     * the configured encoder.
     */
    @Bean
    JwtEncoder jwtEncoder(Keys keys, IdentityOptions options) {
        var key =
                new com.nimbusds.jose.jwk.RSAKey.Builder(keys.publicKey())
                        .privateKey(keys.privateKey())
                        .keyID(options.keyId())
                        .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    /**
     * Allows RS256 only and requires issuer, audience, expiry, access purpose, canonical UUID
     * subject/family and a valid tenant identifier. Membership is checked separately by
     * IdentityService.
     */
    @Bean
    JwtDecoder jwtDecoder(Keys keys, IdentityOptions options) {
        var decoder =
                NimbusJwtDecoder.withPublicKey(keys.publicKey())
                        .signatureAlgorithm(SignatureAlgorithm.RS256)
                        .build();
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        new JwtTimestampValidator(Duration.ZERO),
                        new JwtIssuerValidator(options.issuer()),
                        new JwtClaimValidator<List<String>>(
                                "aud", aud -> aud != null && aud.contains(options.audience())),
                        new JwtClaimValidator<String>("token_use", "access"::equals),
                        new JwtClaimValidator<String>("sub", TokenConfiguration::uuid),
                        new JwtClaimValidator<String>("sid", TokenConfiguration::uuid),
                        new JwtClaimValidator<String>(
                                "tenant_id",
                                value ->
                                        value != null
                                                && value.matches(
                                                        "[A-Za-z0-9][A-Za-z0-9_-]{0,127}")),
                        new JwtClaimValidator<java.time.Instant>(
                                "exp", java.util.Objects::nonNull)));
        return decoder;
    }

    /**
     * Recognizes canonical lower-case UUID strings; absent, abbreviated or malformed values are
     * rejected.
     */
    private static boolean uuid(String value) {
        try {
            return value != null && java.util.UUID.fromString(value).toString().equals(value);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
