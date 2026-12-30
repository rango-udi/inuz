package els.inuz.platform.core.adapter.audit;

import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

/**
 * JDBC audit adapter sharing the caller's transaction connection and transaction-local tenant
 * setting.
 *
 * <p>After a successful append it restores the previous database scope. A storage failure must
 * leave the transaction boundary so rollback clears transaction-local state; do not catch it and
 * continue as if auditing succeeded.
 */
@Component
final class JdbcAuditTrail implements AuditTrail {
    /** The template that joins the same transaction-bound DataSource connection. */
    private final JdbcTemplate jdbc;

    /**
     * Receives the JDBC access used for tenant-scoped audit inserts.
     *
     * @param jdbc the template for the application transaction manager's DataSource
     */
    JdbcAuditTrail(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Uses an untargeted conflict check because a targeted check would require read-policy
     * access to a newly inserted global audit row.
     */
    public void append(
            UUID eventId, String tenantId, UUID actorId, String operation, UUID resourceId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Audit writes require an active transaction");
        String previous =
                jdbc.queryForObject("select current_setting('app.tenant_id',true)", String.class);
        if (previous != null && !previous.isEmpty() && !previous.equals(tenantId))
            throw new BusinessException(CoreError.INVALID_DATA);
        jdbc.queryForObject(
                "select set_config('app.tenant_id', ?, true)",
                String.class,
                tenantId == null ? "" : tenantId);
        // event_id is the only unique constraint. An explicit conflict target would require
        // SELECT-policy access even for a new global identity row that must remain hidden.
        jdbc.update(
                "insert into"
                    + " audit_log(event_id,tenant_id,actor_id,operation,resource_id,occurred_at)"
                    + " values (?,?,?,?,?,current_timestamp) on conflict do nothing",
                eventId,
                tenantId,
                actorId,
                operation,
                resourceId);
        jdbc.queryForObject(
                "select set_config('app.tenant_id', ?, true)",
                String.class,
                previous == null ? "" : previous);
    }
}
