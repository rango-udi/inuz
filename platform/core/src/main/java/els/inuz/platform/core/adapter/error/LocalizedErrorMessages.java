package els.inuz.platform.core.adapter.error;

import els.inuz.platform.core.contract.error.ErrorCode;
import els.inuz.platform.core.contract.error.ErrorMessages;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * MessageSource adapter selecting Vietnamese for language vi and English otherwise.
 *
 * <p>Missing entries use a safe generic message/action while preserving the supplied machine code;
 * system locale is not an implicit translation policy.
 */
@Component
final class LocalizedErrorMessages implements ErrorMessages {
    /**
     * The application's configured message bundles, including code.message and code.action keys.
     */
    private final MessageSource source;

    /**
     * Receives the configured module message sources.
     *
     * @param source the Spring message source with the selected resource bundles
     */
    LocalizedErrorMessages(MessageSource source) {
        this.source = source;
    }

    /** {@inheritDoc} */
    public Text resolve(ErrorCode error, Locale locale) {
        Locale selected =
                "vi".equals(locale.getLanguage()) ? Locale.forLanguageTag("vi") : Locale.ENGLISH;
        String code = error.code();
        return new Text(
                code,
                source.getMessage(
                        code + ".message", null, "The operation could not be completed.", selected),
                source.getMessage(
                        code + ".action",
                        null,
                        "Check the request and contact the operator if the problem persists.",
                        selected));
    }
}
