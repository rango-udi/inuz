package els.inuz.feature.sample.config;

import els.inuz.feature.sample.application.SampleService;
import els.inuz.platform.settings.contract.definition.*;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/** Registers the sample creation policy with its backwards-compatible enabled default. */
@Component
final class SampleSettingDefinitions implements SettingDefinitionProvider {
    /** {@inheritDoc} */
    public Collection<SettingDefinition> definitions() {
        return List.of(
                new SettingDefinition(SampleService.CREATE_ENABLED, SettingType.BOOLEAN, "true"));
    }
}
