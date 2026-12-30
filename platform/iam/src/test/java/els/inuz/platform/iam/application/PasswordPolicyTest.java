package els.inuz.platform.iam.application;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;

import org.junit.jupiter.api.Test;

/** Checks synthetic password hashing and byte limits without connecting to identity storage. */
class PasswordPolicyTest {
    /**
     * Builds the password policy with known fixture settings and a low supported bcrypt work
     * factor.
     */
    private PasswordPolicy policy() {
        return new PasswordPolicy(
                new IdentityOptions(
                        "issuer", "aud", "key", "", "", 900, 600, 12, 72, 10, false, "multi", ""));
    }

    /**
     * Verifies a stored hash can match, wrong input cannot match and an absent account never
     * authenticates.
     */
    @Test
    void encodedPasswordsAndMissingAccountsUseSafeMatching() {
        var policy = policy();
        var encoded = policy.encode("a-valid-password-123");
        assertTrue(encoded.startsWith("{bcrypt}"));
        assertNotEquals(encoded, "a-valid-password-123");
        assertTrue(policy.matches("a-valid-password-123", encoded));
        assertFalse(policy.matches("wrong-password-123", encoded));
        assertFalse(policy.matches("valid-but-unknown", null));
    }

    /**
     * Uses multibyte text to require the pre-bcrypt UTF-8 limit and checks that oversized inputs
     * are rejected, not truncated.
     */
    @Test
    void utf8ByteLimitPreventsSilentBcryptTruncation() {
        var policy = policy();
        assertThrows(BusinessException.class, () -> policy.encode("short"));
        assertThrows(BusinessException.class, () -> policy.encode("a".repeat(73)));
        assertThrows(BusinessException.class, () -> policy.encode("á".repeat(37)));
        String encoded = policy.encode("a".repeat(72));
        assertFalse(policy.matches("a".repeat(72) + "b", encoded));
    }
}
