package els.inuz.platform.core.contract.operation;

/** The application composition verifies required operational services before accepting new work. */
public interface OperationalGuard {
    void check();
}
