package els.inuz.platform.settings.application;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.settings.contract.definition.*;
import els.inuz.platform.settings.contract.error.SettingsError;

import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Immutable selected-application definitions, bounded to 100 keys so list responses stay finite.
 */
@Component
public final class SettingRegistry {
    /** Sorted immutable definitions; values are non-secret code-owned defaults. */
    private final Map<String, SettingDefinition> definitions;

    /**
     * Collects providers once and refuses duplicates, null registrations or an oversized catalog.
     *
     * @param providers the definitions from selected application modules
     */
    public SettingRegistry(List<SettingDefinitionProvider> providers) {
        var found = new TreeMap<String, SettingDefinition>();
        if (providers == null) throw invalid("Missing tenant setting providers");
        for (var provider : providers) {
            if (provider == null) throw invalid("Null tenant setting provider");
            var selected = provider.definitions();
            if (selected == null) throw invalid("Missing tenant setting definitions");
            for (var definition : selected) {
                if (definition == null) throw invalid("Null tenant setting definition");
                if (found.putIfAbsent(definition.key(), definition) != null)
                    throw invalid("Duplicate tenant setting key: " + definition.key());
            }
        }
        if (found.size() > 100) throw invalid("Tenant setting catalog exceeds 100 keys");
        definitions = Collections.unmodifiableMap(found);
    }

    /**
     * Builds a startup diagnostic with safe registration context, never default or override values.
     */
    private static IllegalStateException invalid(String message) {
        return new IllegalStateException(SettingsError.INVALID_DEFINITION.code() + ": " + message);
    }

    /**
     * @return the sorted bounded selected-module definitions
     */
    public Collection<SettingDefinition> all() {
        return definitions.values();
    }

    /**
     * Looks up a literal key without accepting dynamic/unregistered configuration.
     *
     * @param key the requested key; null is treated as unknown
     * @return its registered definition
     * @throws BusinessException if absent
     */
    public SettingDefinition required(String key) {
        if (key == null || !definitions.containsKey(key))
            throw new BusinessException(SettingsError.UNKNOWN_KEY);
        return definitions.get(key);
    }
}
