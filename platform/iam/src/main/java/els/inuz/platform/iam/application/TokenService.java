package els.inuz.platform.iam.application;

import els.inuz.platform.iam.contract.identity.CurrentUser;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.*;

@Component
public final class TokenService {
    private final JwtEncoder encoder;
    private final IdentityOptions options;

    public TokenService(JwtEncoder encoder, IdentityOptions options) {
        this.encoder = encoder;
        this.options = options;
    }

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
