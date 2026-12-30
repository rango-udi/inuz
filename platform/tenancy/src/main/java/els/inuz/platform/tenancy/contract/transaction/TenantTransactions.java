package els.inuz.platform.tenancy.contract.transaction;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.tenancy.contract.context.TenantContext;
import els.inuz.platform.tenancy.contract.error.TenantError;

import jakarta.persistence.EntityManager;

import org.hibernate.Session;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Runs work with a Hibernate tenant and PostgreSQL RLS scope on the same transaction connection.
 *
 * <p>Inject this component into an application service. After obtaining a verified actor, {@code
 * transactions.read(actor.tenantId(), TenantContext::required)} returns that actor's tenant from
 * inside the transaction. For writes, perform repository mutations inside the supplied lambda. Do
 * not open an unscoped JPA session first or switch tenant inside an existing transaction.
 * Exceptions must leave the transaction boundary so the transaction manager can roll back.
 *
 * <p>Compatible existing transactions are joined with the default propagation. Requested read-only
 * mode applies to a new transaction; PostgreSQL local settings last until the owning transaction
 * ends.
 */
@Component
public final class TenantTransactions {
    /** The transaction-bound JPA proxy; its underlying session must match the selected tenant. */
    private final EntityManager entityManager;

    /** The application transaction manager that owns the JDBC connection and commit/rollback. */
    private final PlatformTransactionManager manager;

    /**
     * The transaction and PostgreSQL statement deadline in seconds; supplied by validated settings.
     */
    private final int timeout;

    /**
     * Wires the transaction boundary and deadline; does not open a session itself.
     *
     * @param entityManager the shared transaction-bound JPA proxy
     * @param manager the manager for the same application DataSource
     * @param timeout the positive deadline in seconds, within the PostgreSQL millisecond range
     */
    public TenantTransactions(
            EntityManager entityManager,
            PlatformTransactionManager manager,
            @org.springframework.beans.factory.annotation.Value(
                            "${inuz.tenancy.transaction-timeout-seconds}")
                    int timeout) {
        this.entityManager = entityManager;
        this.manager = manager;
        this.timeout = timeout;
    }

    /**
     * Runs tenant-scoped read work, requesting read-only mode when a new transaction is started.
     *
     * @param <T> the result type
     * @param verifiedTenant the organization already authorized by the caller
     * @param work the synchronous read work; do not transfer it to another thread
     * @return the value supplied by the work, including null if the work returns null
     */
    public <T> T read(String verifiedTenant, Supplier<T> work) {
        return run(verifiedTenant, true, work);
    }

    /**
     * Runs mutations in the selected tenant transaction. A new transaction commits on normal
     * completion; a joined outer transaction remains owned by its caller.
     *
     * @param <T> the result type
     * @param verifiedTenant the organization already authorized by the caller
     * @param work the synchronous mutation, including its audit or event publication
     * @return the work result after the boundary succeeds, not proof of an enclosing transaction's
     *     commit
     */
    public <T> T write(String verifiedTenant, Supplier<T> work) {
        return run(verifiedTenant, false, work);
    }

    /**
     * Opens the thread scope before the transaction, checks the Hibernate tenant, and sets local
     * tenant and statement deadlines on that same JDBC connection. The scope closes when the
     * transaction boundary exits.
     */
    private <T> T run(String tenant, boolean readOnly, Supplier<T> work) {
        try (var ignored = TenantContext.open(tenant)) {
            var tx = new TransactionTemplate(manager);
            tx.setReadOnly(readOnly);
            tx.setTimeout(timeout);
            return tx.execute(
                    status -> {
                        var session = entityManager.unwrap(Session.class);
                        if (!java.util.Objects.equals(session.getTenantIdentifierValue(), tenant))
                            throw new BusinessException(TenantError.SETUP_FAILED);
                        session.doWork(
                                connection -> {
                                    try (var statement =
                                            connection.prepareStatement(
                                                    "select set_config('app.tenant_id', ?,"
                                                            + " true)")) {
                                        statement.setString(1, tenant);
                                        statement.execute();
                                    }
                                    try (var statement =
                                            connection.prepareStatement(
                                                    "select set_config('statement_timeout', ?,"
                                                            + " true)")) {
                                        statement.setString(1, Long.toString(timeout * 1000L));
                                        statement.execute();
                                    }
                                });
                        return work.get();
                    });
        }
    }
}
