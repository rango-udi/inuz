package els.inuz.platform.settings.contract.value;

/**
 * Effective application configuration inside a caller-established trusted TenantContext. Inject the
 * bean and call {@code settings.requireEnabled("sample.entries.create-enabled")} inside the same
 * TenantTransactions write lambda that creates the protected resource. Values are read from
 * PostgreSQL on every call; there is no process cache. A flag does not cancel work already admitted
 * by an earlier read, and does not replace permission checks.
 */
public interface TenantSettings {
    /**
     * Reads a registered key in the current trusted tenant, joining a compatible transaction.
     *
     * @param key the code-registered key
     * @return the canonical override or default
     */
    String value(String key);

    /**
     * Reads a BOOLEAN key; using a different type is an invalid-value business error.
     *
     * @param key the registered flag
     * @return the effective boolean value
     */
    boolean enabled(String key);

    /**
     * Rejects an operation when its registered BOOLEAN key is false.
     *
     * @param key the registered flag
     * @throws els.inuz.platform.core.contract.error.BusinessException if false or invalid
     */
    void requireEnabled(String key);
}
