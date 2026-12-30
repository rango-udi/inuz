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

@Configuration(proxyBeanMethods = false)
class TokenConfiguration {
    record Keys(RSAPrivateKey privateKey, RSAPublicKey publicKey) {}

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

    @Bean
    JwtEncoder jwtEncoder(Keys keys, IdentityOptions options) {
        var key =
                new com.nimbusds.jose.jwk.RSAKey.Builder(keys.publicKey())
                        .privateKey(keys.privateKey())
                        .keyID(options.keyId())
                        .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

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

    private static boolean uuid(String value) {
        try {
            return value != null && java.util.UUID.fromString(value).toString().equals(value);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
