package els.inuz.platform.notification.contract.inbox;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable recipient-facing view; the server never returns its internal source-event/actor IDs.
 *
 * @param id notification identity
 * @param title literal plain-text title
 * @param body literal plain-text body; a UI must render it as text rather than trusted HTML
 * @param languageTag language selected by the producer, not the language of this read request
 * @param resourceId linked resource identifier; its API performs its own permission checks
 * @param createdAt delivery instant at UTC offset
 * @param readAt first acknowledgement instant, or null when unread
 * @param read whether readAt is present
 */
public record NotificationView(
        UUID id,
        String title,
        String body,
        String languageTag,
        UUID resourceId,
        OffsetDateTime createdAt,
        OffsetDateTime readAt,
        boolean read) {}
