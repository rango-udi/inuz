package els.inuz.platform.iam.contract.error;

import els.inuz.platform.core.contract.error.ErrorCode;

/**
 * Identity, permission and authentication-policy conditions; codes remain stable across
 * translations.
 */
public enum IamError implements ErrorCode {
    /** The supplied login credentials or tenant selection cannot authenticate an account. */
    AUTHENTICATION("INUZ-IAM-E0001"),
    /** An access token or its server-side family is invalid for the request. */
    TOKEN("INUZ-IAM-E0002"),
    /** A refresh token is absent, expired, revoked, malformed or already used. */
    REFRESH("INUZ-IAM-E0003"),
    /** The caller lacks the required membership or permission. */
    DENIED("INUZ-IAM-E0004"),
    /**
     * Configured signing files are unsafe, malformed, too small or do not form a matching RSA pair.
     */
    KEY("INUZ-IAM-E0005"),
    /** The applicable request bucket has no capacity or a new key cannot be admitted. */
    RATE_LIMIT("INUZ-IAM-W0001"),
    /** A new password violates the configured character or UTF-8 byte limits. */
    PASSWORD("INUZ-IAM-W0002");

    /** The registered identity diagnostic identifier. */
    private final String code;

    /**
     * Binds the condition to its registered diagnostic code.
     *
     * @param code the stable IAM identifier
     */
    IamError(String code) {
        this.code = code;
    }

    /** {@inheritDoc} */
    public String code() {
        return code;
    }
}
