package els.inuz.platform.tenancy.contract.context;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.tenancy.contract.error.TenantError;

/**
 * A trusted, thread-local tenant scope, not a parser for unverified request parameters.
 *
 * <pre>{@code
 * try (var scope = TenantContext.open("tenant-a")) {
 *     String selected = TenantContext.required(); // "tenant-a"
 * }
 * String restored = TenantContext.current(); // null if there was no outer scope
 * }</pre>
 *
 * <p>Only use a tenant already verified by IAM or trusted internal event delivery. Close on the
 * creating thread, in reverse nesting order. A new thread does not inherit this scope. Opening a
 * scope alone does not start a database transaction or configure PostgreSQL RLS.
 */
public final class TenantContext implements AutoCloseable {
    /** The tenant selected on the current thread; absent outside an explicit scope. */
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    /** The same-tenant outer value to restore on close; null for the outermost scope. */
    private final String previous;

    /**
     * Validates the identifier and captures the outer scope before selecting the tenant.
     *
     * @param tenant the trusted ASCII identifier, 1–128 letters/digits/underscore/hyphen with an
     *     alphanumeric first character
     * @throws BusinessException if the identifier is invalid or nesting would change tenant
     */
    private TenantContext(String tenant) {
        if (tenant == null || !tenant.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,127}"))
            throw new BusinessException(TenantError.REQUIRED);
        previous = CURRENT.get();
        if (previous != null && !previous.equals(tenant))
            throw new BusinessException(TenantError.MISMATCH);
        CURRENT.set(tenant);
    }

    /**
     * Selects one verified tenant until the returned scope is closed.
     *
     * @param verifiedTenant a server-verified identifier, such as {@code tenant-a}
     * @return the scope to place in try-with-resources
     * @throws BusinessException if the identifier is invalid or differs from an outer scope
     */
    public static TenantContext open(String verifiedTenant) {
        return new TenantContext(verifiedTenant);
    }

    /**
     * Inspects the scope without requiring one to exist.
     *
     * @return the selected tenant, or null when this thread has no scope
     */
    public static String current() {
        return CURRENT.get();
    }

    /**
     * Obtains the selected tenant for work that cannot run unscoped.
     *
     * @return the current non-null tenant
     * @throws BusinessException with the required-tenant code when no scope exists
     */
    public static String required() {
        if (current() == null) throw new BusinessException(TenantError.REQUIRED);
        return current();
    }

    /**
     * Restores the captured outer scope, or removes the thread-local value for the outermost scope.
     * The caller must close on the creating thread in nesting order.
     */
    public void close() {
        if (previous == null) CURRENT.remove();
        else CURRENT.set(previous);
    }
}
