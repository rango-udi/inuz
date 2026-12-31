package els.inuz.platform.settings.contract.definition;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.settings.contract.error.SettingsError;

/**
 * One non-secret setting registered by application code, not created by API clients. Example:
 * {@code new SettingDefinition("sample.entries.create-enabled", SettingType.BOOLEAN, "true")}.
 * Defaults are immutable for this running application; changing a default requires a code
 * deployment.
 *
 * @param key the dotted lower-case key, at most 128 ASCII characters
 * @param type the required closed value type
 * @param defaultValue the canonical value used when no tenant override is active
 */
public record SettingDefinition(String key, SettingType type, String defaultValue) {
    /**
     * Rejects malformed registrations at startup without exposing default values in diagnostics.
     *
     * @param key the stable module-qualified key
     * @param type the supported type
     * @param defaultValue the validated non-secret default
     * @throws IllegalArgumentException if the definition cannot be registered
     */
    public SettingDefinition {
        if (key == null
                || key.length() > 128
                || !key.matches("[a-z][a-z0-9-]*(\\.[a-z][a-z0-9-]*)+")
                || type == null)
            throw new IllegalArgumentException(
                    SettingsError.INVALID_DEFINITION.code()
                            + ": Invalid tenant setting definition");
        try {
            type.validate(defaultValue);
        } catch (BusinessException ex) {
            throw new IllegalArgumentException(
                    SettingsError.INVALID_DEFINITION.code() + ": Invalid tenant setting default");
        }
    }
}
