package els.inuz.platform.notification.contract.delivery;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.notification.contract.error.NotificationError;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * One trusted, already-localized plain-text delivery. Tenant comes from the verified transaction,
 * never this object. Reuse eventId and recipientId only for the same source identity; the first
 * rendered text is retained.
 *
 * @param eventId stable source event identity, retained on replay
 * @param actorId authenticated account responsible for the source action
 * @param recipientId account receiving the message in the current tenant
 * @param resourceId source resource identity, not permission to access that resource
 * @param title nonblank single-line text, at most 256 UTF-8 bytes
 * @param body nonblank text, at most 4096 UTF-8 bytes; LF and TAB are allowed
 * @param languageTag selected canonical language, en or vi; preserved for asynchronous delivery
 */
public record Delivery(
        UUID eventId,
        UUID actorId,
        UUID recipientId,
        UUID resourceId,
        String title,
        String body,
        String languageTag) {
    /** Validates identifiers and literal content without logging, trimming or interpreting HTML. */
    public Delivery {
        if (eventId == null
                || actorId == null
                || recipientId == null
                || resourceId == null
                || !("en".equals(languageTag) || "vi".equals(languageTag))) throw invalid();
        validateText(title, 256, false);
        validateText(body, 4096, true);
    }

    /** Rejects invalid Unicode and control characters before encoding the bounded literal text. */
    private static void validateText(String text, int maximum, boolean multiline) {
        if (text == null || text.isBlank() || text.length() > maximum) throw invalid();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!multiline && (c == '\u2028' || c == '\u2029')) throw invalid();
            if (Character.isISOControl(c) && !(multiline && (c == '\n' || c == '\t')))
                throw invalid();
            if (Character.isHighSurrogate(c)) {
                if (++i >= text.length() || !Character.isLowSurrogate(text.charAt(i)))
                    throw invalid();
            } else if (Character.isLowSurrogate(c)) throw invalid();
        }
        if (text.getBytes(StandardCharsets.UTF_8).length > maximum) throw invalid();
    }

    /** Builds a content-free diagnostic. */
    private static BusinessException invalid() {
        return new BusinessException(NotificationError.INVALID_INPUT);
    }
}
