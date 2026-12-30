package els.inuz.platform.core.contract.error;

import java.util.Locale;

/**
 * Resolves an error identifier into display text without changing the identifier.
 *
 * <p>The application supplies a message-source implementation. For an injected {@code messages}
 * bean, {@code messages.resolve(CoreError.INVALID_DATA, Locale.forLanguageTag("vi-VN"))} returns
 * Vietnamese text when supported; the current implementation falls back to English for other
 * languages.
 */
public interface ErrorMessages {
    /**
     * Immutable fields used by HTTP errors and GraphQL user-error payloads; construction itself
     * does not validate the strings.
     *
     * @param code the language-independent diagnostic identifier
     * @param message the human-readable explanation of the condition
     * @param action the corrective action or next step shown to the reader
     */
    record Text(String code, String message, String action) {}

    /**
     * Looks up the message and corrective action for one condition.
     *
     * @param error a non-null registered condition
     * @param locale the non-null language preference of the caller
     * @return the original code with a localized message and suggested action
     */
    Text resolve(ErrorCode error, Locale locale);
}
