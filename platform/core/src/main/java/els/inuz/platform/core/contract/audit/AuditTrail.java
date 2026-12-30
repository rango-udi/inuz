package els.inuz.platform.core.contract.audit;

import java.util.UUID;

/**
 * Append within the caller's transaction; a null tenant identifies a global identity operation.
 * eventId is the stable delivery deduplication key.
 */
public interface AuditTrail {
    void append(UUID eventId, String tenantId, UUID actorId, String operation, UUID resourceId);
}
