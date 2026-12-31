package els.inuz.platform.settings.contract.definition;

import java.util.Collection;

/**
 * Registers a selected module's non-secret keys through a Spring bean. For example, return {@code
 * List.of(new SettingDefinition("sample.entries.create-enabled", SettingType.BOOLEAN, "true"))}.
 * Registration neither grants permissions nor modifies stored tenant overrides.
 */
public interface SettingDefinitionProvider {
    /**
     * @return immutable definitions owned by this module; keys must be unique across all providers
     */
    Collection<SettingDefinition> definitions();
}
