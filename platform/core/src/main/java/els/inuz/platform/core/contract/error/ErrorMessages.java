package els.inuz.platform.core.contract.error;

import java.util.Locale;

public interface ErrorMessages {
    record Text(String code, String message, String action) {}

    Text resolve(ErrorCode error, Locale locale);
}
