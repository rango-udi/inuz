package els.inuz.feature.sample.contract;

import java.util.UUID;

/**
 * Trusted internal delivery metadata stored in the same transaction as entry creation.
 *
 * <p>The listener opens its own tenant transaction after the originating commit. Keep the event ID
 * when replaying the same delivery. This persisted Java type name must not be renamed without a
 * stored-event compatibility plan. It deliberately carries no entry title, body or credentials.
 *
 * @param eventId the stable audit/delivery deduplication identity
 * @param tenantId the verified tenant of the originating transaction
 * @param actorId the authenticated account that created the entry
 * @param entryId the identity assigned to the persisted entry
 */
public record SampleEntryCreated(UUID eventId, String tenantId, UUID actorId, UUID entryId) {}
