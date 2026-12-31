package els.inuz.platform.settings.contract.error;

import els.inuz.platform.core.contract.error.ErrorCode;

/** Tenant application-setting failures, separate from tools.settings file-configuration errors. */
public enum SettingsError implements ErrorCode {
    /** No selected module registered the requested key. */
    UNKNOWN_KEY("INUZ-TENANTSETTINGS-E0001"),
    /** A supplied or persisted value violates the registered type or supported size. */
    INVALID_VALUE("INUZ-TENANTSETTINGS-E0002"),
    /** The registered boolean flag currently prevents the requested operation. */
    FEATURE_DISABLED("INUZ-TENANTSETTINGS-E0003"),
    /**
     * A selected module registered a duplicate, missing, malformed or oversized definition catalog.
     */
    INVALID_DEFINITION("INUZ-TENANTSETTINGS-E0004"),
    /** A different writer changed this setting after the client's last read. */
    CONCURRENT_UPDATE("INUZ-TENANTSETTINGS-W0001");

    /** Stable identifier used by API clients and localized message bundles. */
    private final String code;

    /** Associates one condition with its immutable diagnostic identifier. */
    SettingsError(String code) {
        this.code = code;
    }

    /** {@inheritDoc} */
    public String code() {
        return code;
    }
}
