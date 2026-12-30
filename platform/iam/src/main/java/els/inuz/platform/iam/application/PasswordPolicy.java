package els.inuz.platform.iam.application;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.error.IamError;

import org.passay.*;
import org.passay.rule.LengthRule;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.*;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Enforces configured new-password lengths and delegates bcrypt hashing/verification to Spring
 * Security.
 *
 * <p>Inject the policy rather than constructing another encoder. Call {@code
 * encode(submittedPassword)} only when storing a new password, then use {@code
 * matches(submittedPassword, storedHash)} at login. The 72-byte UTF-8 limit rejects input before
 * bcrypt instead of silently truncating it. The policy does not impose an additional
 * character-composition rule.
 */
@Component
public final class PasswordPolicy {
    /** Validated character-length bounds and bcrypt work factor. */
    private final IdentityOptions options;

    /** A delegating encoder writing the {@code bcrypt} identifier with each stored hash. */
    private final PasswordEncoder encoder;

    /**
     * A generated encoded value used when no account hash exists; never stored as an account
     * password.
     */
    private final String dummy;

    /**
     * Builds the encoder and spends one bcrypt operation creating the dummy verification hash.
     *
     * @param options the validated password and identity settings
     */
    public PasswordPolicy(IdentityOptions options) {
        this.options = options;
        encoder =
                new DelegatingPasswordEncoder(
                        "bcrypt",
                        Map.of("bcrypt", new BCryptPasswordEncoder(options.bcryptStrength())));
        dummy = encoder.encode(java.util.UUID.randomUUID().toString());
    }

    /**
     * Checks the configured character range and 72 UTF-8 bytes before hashing.
     *
     * @param password the new plaintext password; never log it
     * @return the delegating-encoder hash including its algorithm identifier
     * @throws BusinessException with the password-policy warning when validation fails
     */
    public String encode(String password) {
        if (password == null
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !new DefaultPasswordValidator(
                                new LengthRule(options.passwordMin(), options.passwordMax()))
                        .validate(new PasswordData(password))
                        .isValid()) throw new BusinessException(IamError.PASSWORD);
        return encoder.encode(password);
    }

    /**
     * Verifies an input against a stored hash. Missing accounts use the dummy hash but always
     * return false; null or oversized input is rejected before encoding work.
     *
     * @param password the submitted plaintext, or null to reject
     * @param encoded the stored delegating-encoder hash, or null for an unknown account
     * @return true only when a non-null stored hash matches
     */
    public boolean matches(String password, String encoded) {
        if (password == null || password.getBytes(StandardCharsets.UTF_8).length > 72) return false;
        return encoder.matches(password, encoded == null ? dummy : encoded) && encoded != null;
    }
}
