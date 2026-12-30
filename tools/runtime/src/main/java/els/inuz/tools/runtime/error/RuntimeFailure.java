package els.inuz.tools.runtime.error;

import java.util.ResourceBundle;

/**
 * A registered CLI diagnostic with an exit code and safe contextual names.
 *
 * <p>For example, {@code RuntimeFailure.settings("E0004", "INUZ_DB_PASSWORD")} reports the missing
 * option name without echoing its value. Messages are loaded from the stable {@code
 * els.inuz.tools.runtime.messages} resource bundle even though this type lives in a subpackage.
 */
public final class RuntimeFailure extends RuntimeException {
    /** The fixed shared diagnostic bundle, also used by CLI help and the collector protocol. */
    private static final ResourceBundle MESSAGES =
            ResourceBundle.getBundle("els.inuz.tools.runtime.messages");

    /** The registered INUZ identifier printed separately from the display message. */
    private final String code;

    /**
     * The CLI result category selected by the caller; this constructor does not infer it from the
     * code.
     */
    private final int exitCode;

    /**
     * Resolves a registered message and appends only nonblank safe context.
     *
     * @param code the non-null existing resource-bundle key
     * @param exitCode the process exit category for the operation
     * @param context a non-null key, path name or identifier; never a secret value
     * @throws java.util.MissingResourceException if the supplied diagnostic code is unregistered
     */
    public RuntimeFailure(String code, int exitCode, String context) {
        super(MESSAGES.getString(code) + (context.isBlank() ? "" : " " + context));
        this.code = code;
        this.exitCode = exitCode;
    }

    /**
     * Exposes the stable diagnostic identifier.
     *
     * @return the INUZ code independent of the display message
     */
    public String code() {
        return code;
    }

    /**
     * Exposes the category the CLI returns to the calling shell.
     *
     * @return the configured process exit code
     */
    public int exitCode() {
        return exitCode;
    }

    /**
     * Builds a settings-family diagnostic with exit category 3.
     *
     * @param suffix the registered suffix, such as E0004
     * @param key the safe offending option name or path label
     * @return the failure to throw or print; no setting value is included
     */
    public static RuntimeFailure settings(String suffix, String key) {
        return new RuntimeFailure("INUZ-SETTINGS-" + suffix, 3, key);
    }
}
