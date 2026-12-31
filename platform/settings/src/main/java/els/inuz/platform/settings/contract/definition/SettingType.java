package els.inuz.platform.settings.contract.definition;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.settings.contract.error.SettingsError;

import java.nio.charset.StandardCharsets;

/**
 * Closed value types with canonical textual wire/storage representations; no JSON or expressions.
 */
public enum SettingType {
    /** Exactly lower-case true or false. */
    BOOLEAN,
    /** Canonical signed decimal Java long, without a plus sign, padding or negative zero. */
    INTEGER,
    /** Literal Unicode text; never interpolated or treated as a secret reference. */
    STRING;

    /** Maximum UTF-8 bytes for one value, including registered defaults. */
    public static final int MAXIMUM_BYTES = 4096;

    /**
     * Checks canonical form without trimming or silently changing user input. For example, BOOLEAN
     * accepts {@code "false"}, while INTEGER rejects {@code "01"}.
     *
     * @param value the non-null literal value; STRING may be empty
     * @return the unchanged validated value
     * @throws BusinessException if syntax, Unicode, NUL or the UTF-8 size bound is invalid
     */
    public String validate(String value) {
        if (value == null || value.indexOf('\0') >= 0) throw invalid();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (++i >= value.length() || !Character.isLowSurrogate(value.charAt(i)))
                    throw invalid();
            } else if (Character.isLowSurrogate(c)) throw invalid();
        }
        if (value.getBytes(StandardCharsets.UTF_8).length > MAXIMUM_BYTES) throw invalid();
        if (this == BOOLEAN && !value.equals("true") && !value.equals("false")) throw invalid();
        if (this == INTEGER) {
            try {
                if (!Long.toString(Long.parseLong(value)).equals(value)) throw invalid();
            } catch (NumberFormatException ex) {
                throw invalid();
            }
        }
        return value;
    }

    /** Builds the safe public error without including submitted configuration text. */
    private static BusinessException invalid() {
        return new BusinessException(SettingsError.INVALID_VALUE);
    }
}
