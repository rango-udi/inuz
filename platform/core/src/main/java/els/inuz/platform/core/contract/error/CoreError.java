package els.inuz.platform.core.contract.error;

/**
 * Common validation, conflict and unexpected-failure codes; each owning module defines its own
 * additional catalog.
 */
public enum CoreError implements ErrorCode {
    /** An input violates a required format, bound or domain rule. */
    INVALID_DATA("INUZ-CORE-E0001"),
    /** A new value conflicts with an existing unique value or provisioning target. */
    CONFLICT("INUZ-CORE-E0003"),
    /** The expected data version is stale; reload before attempting another change. */
    CONCURRENT_UPDATE("INUZ-CORE-W0001"),
    /** A resource is absent or outside the caller's permitted scope; do not disclose which. */
    NOT_AVAILABLE("INUZ-CORE-W0002"),
    /** An unclassified system failure whose internal details must stay on the server. */
    UNEXPECTED("INUZ-CORE-E9999");

    /** The registered identifier; its value is independent of enum names and translations. */
    private final String code;

    /**
     * Associates the condition with the identifier in the diagnostic catalog.
     *
     * @param code the stable INUZ diagnostic identifier
     */
    CoreError(String code) {
        this.code = code;
    }

    /** {@inheritDoc} */
    public String code() {
        return code;
    }
}
