package els.inuz.platform.iam.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public record IdentityOptions(
        @Value("${inuz.iam.issuer}") String issuer,
        @Value("${inuz.iam.audience}") String audience,
        @Value("${inuz.iam.key-id}") String keyId,
        @Value("${inuz.iam.private-key}") String privateKey,
        @Value("${inuz.iam.public-key}") String publicKey,
        @Value("${inuz.iam.access-ttl}") long accessTtl,
        @Value("${inuz.iam.refresh-ttl}") long refreshTtl,
        @Value("${inuz.iam.password-min}") int passwordMin,
        @Value("${inuz.iam.password-max}") int passwordMax,
        @Value("${inuz.iam.bcrypt-strength}") int bcryptStrength,
        @Value("${inuz.iam.registration-enabled:false}") boolean registrationEnabled,
        @Value("${inuz.tenancy.mode}") String tenantMode,
        @Value("${inuz.tenancy.fixed-id}") String fixedTenant) {}
