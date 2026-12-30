package els.inuz.platform.tenancy.contract.error;

import els.inuz.platform.core.contract.error.ErrorCode;

/**
 * Tenant-scope and database-protection conditions used without exposing another organization's
 * data.
 */
public enum TenantError implements ErrorCode {
    /** No valid trusted tenant has been established for the operation. */
    REQUIRED("INUZ-TENANCY-E0001"),
    /** A nested scope or request source disagrees with the already selected tenant. */
    MISMATCH("INUZ-TENANCY-E0002"),
    /** The caller has no authorized access to the selected organization. */
    DENIED("INUZ-TENANCY-E0003"),
    /** The Hibernate session was opened for a different tenant than the transaction scope. */
    SETUP_FAILED("INUZ-TENANCY-E0004"),
    /** Runtime database privileges or required row-security flags are unsafe. */
    PROTECTION_NOT_READY("INUZ-TENANCY-E0006");

    /** The immutable registered diagnostic identifier. */
    private final String code;

    /**
     * Associates a tenant condition with its diagnostic catalog entry.
     *
     * @param code the stable tenant diagnostic identifier
     */
    TenantError(String code) {
        this.code = code;
    }

    /** {@inheritDoc} */
    public String code() {
        return code;
    }
}
