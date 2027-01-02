package els.inuz.platform.notification.contract.error;

import els.inuz.platform.core.contract.error.ErrorCode;

/** Stable inbox diagnostics without exposing another recipient's message or submitted content. */
public enum NotificationError implements ErrorCode {
    /** The requested notification is absent or belongs to another recipient or tenant. */
    NOT_AVAILABLE("INUZ-NOTIFICATION-E0001"),
    /** A page bound, identifier or delivery field violates the supported contract. */
    INVALID_INPUT("INUZ-NOTIFICATION-E0002"),
    /** A cursor is malformed or belongs to another actor, tenant or unread filter. */
    INVALID_CURSOR("INUZ-NOTIFICATION-E0003"),
    /** A repeated event/recipient identity carries a different actor, resource or language. */
    CONFLICTING_DELIVERY("INUZ-NOTIFICATION-E0004"),
    /** The trusted recipient does not have a membership in the current delivery tenant. */
    RECIPIENT_UNAVAILABLE("INUZ-NOTIFICATION-E0005");

    /** Language-independent diagnostic identifier. */
    private final String code;

    /** Associates a condition with its permanent identifier. */
    NotificationError(String code) {
        this.code = code;
    }

    /** {@inheritDoc} */
    public String code() {
        return code;
    }
}
