package els.inuz.platform.iam.application;

import els.inuz.platform.iam.contract.identity.CurrentUser;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.*;

/**
 * Issues RS256 access tokens through the configured Spring Security encoder.
 *
 * <p>Only call after membership verification and creation/locking of the corresponding family.
 * Tokens carry identity, tenant, issuer, audience and family claims; permissions are reloaded by
 * IAM rather than trusted from claims.
 */
@Component
public final class TokenService {
    /** The configured RSA JWT encoder; private key material is owned by its configuration. */
    private final JwtEncoder encoder;

    /** Issuer, audience, key ID and access lifetime from validated settings. */
    private final IdentityOptions options;

    /**
     * Connects the configured signer and claim/lifetime settings.
     *
     * @param encoder the configured RS256 JWT encoder
     * @param options the validated identity settings
     */
    public TokenService(JwtEncoder encoder, IdentityOptions options) {
        this.encoder = encoder;
        this.options = options;
    }

    /**
     * Builds and signs one access token with a fresh token ID and current issue time.
     *
     * @param user the already verified account and selected tenant
     * @param family the existing or transactionally created family ID
     * @return the signed bearer token; do not log or persist it as a refresh token
     */
    public String issue(CurrentUser user, UUID family) {
        Instant now = Instant.now();
        var claims =
                JwtClaimsSet.builder()
                        .issuer(options.issuer())
                        .audience(List.of(options.audience()))
                        .subject(user.id().toString())
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(options.accessTtl()))
                        .id(UUID.randomUUID().toString())
                        .claim("tenant_id", user.tenantId())
                        .claim("sid", family.toString())
                        .claim("token_use", "access")
                        .build();
        return encoder.encode(
                        JwtEncoderParameters.from(
                                JwsHeader.with(SignatureAlgorithm.RS256)
                                        .keyId(options.keyId())
                                        .build(),
                                claims))
                .getTokenValue();
    }
}
