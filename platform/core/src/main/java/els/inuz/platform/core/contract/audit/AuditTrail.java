package els.inuz.platform.core.contract.audit;

import java.util.UUID;

/**
 * Appends audit metadata inside an existing caller transaction.
 *
 * <p>Call {@code append(eventId, tenantId, actorId, "sample.entry.updated", entryId)} after the
 * corresponding change, before committing that transaction. Reuse {@code eventId} only when
 * delivering the same event again; a duplicate key does not create a second audit row. A null
 * tenant represents a global identity operation, not permission to read all tenants. Never place
 * entry content or credentials in the operation or identifiers.
 */
public interface AuditTrail {
    /**
     * Writes one audit event atomically with the caller's change. The caller must establish a
     * trusted tenant and transaction first.
     *
     * @param eventId the stable delivery identity used to suppress duplicate inserts
     * @param tenantId the verified tenant, or null for an unscoped global identity operation
     * @param actorId the account that performed the operation
     * @param operation a bounded technical action name, such as {@code sample.entry.updated}
     * @param resourceId the affected resource identity
     * @throws IllegalStateException if no transaction is active
     * @throws els.inuz.platform.core.contract.error.BusinessException if an existing database
     *     tenant scope conflicts with the supplied tenant
     */
    void append(UUID eventId, String tenantId, UUID actorId, String operation, UUID resourceId);
}
