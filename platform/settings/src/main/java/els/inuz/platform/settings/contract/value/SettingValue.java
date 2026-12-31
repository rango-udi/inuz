package els.inuz.platform.settings.contract.value;

import els.inuz.platform.settings.contract.definition.SettingType;

import java.util.Objects;

/**
 * Effective tenant-local view. An untouched default has version 0; a reset keeps its row and
 * increasing version, preventing an old version-0 write from succeeding after a set/reset cycle. Do
 * not store credentials here or log the generated toString value.
 *
 * @param key the registered key
 * @param type the registered type
 * @param value the effective canonical value
 * @param defaultValue the code-owned fallback
 * @param version the non-negative compare-and-set version
 * @param overridden whether the effective value comes from a stored non-null override
 */
public record SettingValue(
        String key,
        SettingType type,
        String value,
        String defaultValue,
        long version,
        boolean overridden) {
    /** Validates required view fields and a non-negative version; no persistence is performed. */
    public SettingValue {
        Objects.requireNonNull(key);
        Objects.requireNonNull(type);
        Objects.requireNonNull(value);
        Objects.requireNonNull(defaultValue);
        if (version < 0) throw new IllegalArgumentException("Invalid setting version");
    }
}
