package els.inuz.platform.core.contract.operation;

/**
 * Application-supplied gate for required operational services.
 *
 * <p>Invoke {@link #check()} before accepting new work. The sample application checks acknowledged
 * file logging and database protections; successful return is a point-in-time check, not a
 * guarantee that a dependency cannot fail during the subsequent operation.
 */
public interface OperationalGuard {
    /**
     * Rejects new work when a required operational condition is not met.
     *
     * @throws els.inuz.platform.core.contract.error.BusinessException when the application cannot
     *     safely accept the operation
     */
    void check();
}
