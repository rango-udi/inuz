package els.inuz.platform.iam.application;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;

import org.junit.jupiter.api.Test;

class PasswordPolicyTest {
    private PasswordPolicy policy() {
        return new PasswordPolicy(
                new IdentityOptions(
                        "issuer", "aud", "key", "", "", 900, 600, 12, 72, 10, false, "multi", ""));
    }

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
