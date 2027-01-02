package els.inuz.platform.notification.application.port.outbound;

import els.inuz.platform.notification.contract.delivery.Delivery;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Persistence within an active tenant transaction; recipient predicates supplement mandatory RLS.
 */
public interface NotificationRepository {
    /**
     * Immutable stored delivery plus a monotonic read receipt.
     *
     * @param id stable UUIDv7 row identity
     * @param delivery source event, recipient and immutable localized content
     * @param createdAt insertion time
     * @param readAt first acknowledgement time, or null
     */
    record Stored(UUID id, Delivery delivery, OffsetDateTime createdAt, OffsetDateTime readAt) {}

    /**
     * Result of a conditional insert or first acknowledgement.
     *
     * @param row the matching row, or null when a requested ID is inaccessible
     * @param changed whether this transaction changed persisted state
     */
    record Change(Stored row, boolean changed) {}

    /** Checks membership existence in the active tenant; revoked members still retain history. */
    boolean recipientExists(UUID recipient);

    /** Inserts once per tenant/event/recipient, or returns the existing immutable delivery. */
    Change deliver(Delivery delivery);

    /** Returns only the selected recipient's row, or null. */
    Stored find(UUID id, UUID recipient);

    /** Returns descending UUIDv7 positions, with a caller-bounded look-ahead limit. */
    List<Stored> list(UUID recipient, UUID after, boolean unreadOnly, int limit);

    /** Counts unread rows for one recipient in the active tenant. */
    long unreadCount(UUID recipient);

    /** Records only the first read instant; repeat calls return the same row without a change. */
    Change markRead(UUID id, UUID recipient);
}
