package els.inuz.feature.sample.contract;

import java.util.UUID;

/** Trusted internal event, persisted with the originating write. Contains no entry content. */
public record SampleEntryCreated(UUID eventId, String tenantId, UUID actorId, UUID entryId) {}
