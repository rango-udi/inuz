package els.inuz.platform.tenancy.contract.context;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.tenancy.contract.error.TenantError;

/**
 * Internal trusted work scope, never an unverified request parameter. Always use
 * try-with-resources.
 */
public final class TenantContext implements AutoCloseable {
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();
    private final String previous;

    private TenantContext(String tenant) {
        if (tenant == null || !tenant.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,127}"))
            throw new BusinessException(TenantError.REQUIRED);
        previous = CURRENT.get();
        if (previous != null && !previous.equals(tenant))
            throw new BusinessException(TenantError.MISMATCH);
        CURRENT.set(tenant);
    }

    public static TenantContext open(String verifiedTenant) {
        return new TenantContext(verifiedTenant);
    }

    public static String current() {
        return CURRENT.get();
    }

    public static String required() {
        if (current() == null) throw new BusinessException(TenantError.REQUIRED);
        return current();
    }

    public void close() {
        if (previous == null) CURRENT.remove();
        else CURRENT.set(previous);
    }
}
