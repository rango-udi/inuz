package els.inuz.platform.tenancy.contract.error;

import els.inuz.platform.core.contract.error.ErrorCode;

public enum TenantError implements ErrorCode {
    REQUIRED("INUZ-TENANCY-E0001"),
    MISMATCH("INUZ-TENANCY-E0002"),
    DENIED("INUZ-TENANCY-E0003"),
    SETUP_FAILED("INUZ-TENANCY-E0004"),
    PROTECTION_NOT_READY("INUZ-TENANCY-E0006");
    private final String code;

    TenantError(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
