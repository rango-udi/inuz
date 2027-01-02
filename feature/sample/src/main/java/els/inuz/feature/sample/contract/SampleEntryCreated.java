package els.inuz.feature.sample.contract;

import java.util.Locale;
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
 * @param languageTag language selected in the source request; missing/unsupported values use en
 */
public record SampleEntryCreated(
        UUID eventId, String tenantId, UUID actorId, UUID entryId, String languageTag) {
    /** Normalizes supported language independently of the future listener thread's locale. */
    public SampleEntryCreated {
        languageTag =
                languageTag != null && Locale.forLanguageTag(languageTag).getLanguage().equals("vi")
                        ? "vi"
                        : "en";
    }

    /** Preserves source compatibility and English fallback for older persisted event payloads. */
    public SampleEntryCreated(UUID eventId, String tenantId, UUID actorId, UUID entryId) {
        this(eventId, tenantId, actorId, entryId, "en");
    }
}
