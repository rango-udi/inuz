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
 * Opens the Hibernate scope before a transaction, then sets PostgreSQL RLS on that same connection.
 */
@Component
public final class TenantTransactions {
    private final EntityManager entityManager;
    private final PlatformTransactionManager manager;
    private final int timeout;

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

    public <T> T read(String verifiedTenant, Supplier<T> work) {
        return run(verifiedTenant, true, work);
    }

    public <T> T write(String verifiedTenant, Supplier<T> work) {
        return run(verifiedTenant, false, work);
    }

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
