package els.inuz.platform.notification.contract.delivery;

import java.util.UUID;

/** Trusted publisher port; it is not a public API for clients to send arbitrary notifications. */
public interface InAppNotifications {
    /**
     * Persists one message in the verified TenantContext, joining its transaction when present. For
     * the same event and recipient, a replay returns the original ID and preserves its first
     * rendered text and read receipt. Different actor/resource/language identity is refused.
     * Rendering/localization belongs to the producer; the inbox never translates literal content or
     * grants resource access.
     *
     * @param delivery validated content and identities from a trusted source event
     * @return stable notification ID, including duplicate delivery
     */
    UUID deliver(Delivery delivery);
}
