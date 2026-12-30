package els.inuz.platform.iam.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Internal settings bound by Spring from the application's validated inuz.settings mapping.
 *
 * <p>Paths identify existing protected PEM files; this record neither creates keys nor validates
 * their contents. TokenConfiguration performs that validation. Durations are in seconds and
 * password bounds are in characters, with an additional UTF-8 byte limit enforced by
 * PasswordPolicy.
 *
 * @param issuer the exact expected issuer claim
 * @param audience the audience that access tokens must contain
 * @param keyId the signing-key identifier placed in the JWT header
 * @param privateKey the path to the operator-supplied PKCS8 PEM private key
 * @param publicKey the path to the matching SPKI PEM public key
 * @param accessTtl the access-token lifetime in seconds
 * @param refreshTtl the absolute family lifetime in seconds
 * @param passwordMin the minimum new-password character length
 * @param passwordMax the maximum new-password character length, at most 72
 * @param bcryptStrength the configured bcrypt work factor, validated as 10–16
 * @param registrationEnabled whether public account registration is enabled; it never grants
 *     membership
 * @param tenantMode the validated {@code single} or {@code multi} selection mode
 * @param fixedTenant the only accepted tenant in single mode; unused in multi mode
 */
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
