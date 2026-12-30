package els.inuz.platform.core.adapter.error;

import els.inuz.platform.core.contract.error.ErrorCode;
import els.inuz.platform.core.contract.error.ErrorMessages;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
final class LocalizedErrorMessages implements ErrorMessages {
    private final MessageSource source;

    LocalizedErrorMessages(MessageSource source) {
        this.source = source;
    }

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
