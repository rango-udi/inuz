package els.inuz.tools.runtime.error;

import java.util.ResourceBundle;

/** A stable diagnostic whose context contains names and safe metadata, never setting values. */
public final class RuntimeFailure extends RuntimeException {
    private static final ResourceBundle MESSAGES =
            ResourceBundle.getBundle("els.inuz.tools.runtime.messages");
    private final String code;
    private final int exitCode;

    public RuntimeFailure(String code, int exitCode, String context) {
        super(MESSAGES.getString(code) + (context.isBlank() ? "" : " " + context));
        this.code = code;
        this.exitCode = exitCode;
    }

    public String code() {
        return code;
    }

    public int exitCode() {
        return exitCode;
    }

    public static RuntimeFailure settings(String suffix, String key) {
        return new RuntimeFailure("INUZ-SETTINGS-" + suffix, 3, key);
    }
}
