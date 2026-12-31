package els.inuz.platform.settings.application;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.settings.contract.definition.*;
import els.inuz.platform.settings.contract.error.SettingsError;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.IntStream;

/** Verifies deterministic catalog snapshots, duplicate detection and response-size bounds. */
class SettingRegistryTest {
    /**
     * Selected registrations are sorted, immutable and detached from provider collection changes.
     */
    @Test
    void immutableSortedSnapshot() {
        var source =
                new ArrayList<>(
                        List.of(
                                new SettingDefinition("z.flag", SettingType.BOOLEAN, "true"),
                                new SettingDefinition("a.flag", SettingType.BOOLEAN, "false")));
        var registry = new SettingRegistry(List.of(() -> source));
        source.clear();
        assertEquals(
                List.of("a.flag", "z.flag"),
                registry.all().stream().map(SettingDefinition::key).toList());
        assertThrows(UnsupportedOperationException.class, () -> registry.all().clear());
        assertThrows(BusinessException.class, () -> registry.required("not.registered"));
        assertThrows(BusinessException.class, () -> registry.required(null));
    }

    /**
     * Duplicate keys are configuration errors even when their declared defaults happen to match.
     */
    @Test
    void rejectsDuplicateRegistrations() {
        var definition = new SettingDefinition("sample.flag", SettingType.BOOLEAN, "true");
        assertTrue(
                assertThrows(
                                IllegalStateException.class,
                                () -> new SettingRegistry(List.of(() -> null)))
                        .getMessage()
                        .startsWith(SettingsError.INVALID_DEFINITION.code()));
        assertThrows(
                IllegalStateException.class,
                () ->
                        new SettingRegistry(
                                List.of(() -> List.of(definition), () -> List.of(definition))));
    }

    /** An application may register at most 100 keys, independently of the number of tenant rows. */
    @Test
    void boundsCatalog() {
        var values =
                IntStream.range(0, 101)
                        .mapToObj(
                                i ->
                                        new SettingDefinition(
                                                "sample.flag" + i, SettingType.BOOLEAN, "true"))
                        .toList();
        assertEquals(100, new SettingRegistry(List.of(() -> values.subList(0, 100))).all().size());
        assertThrows(IllegalStateException.class, () -> new SettingRegistry(List.of(() -> values)));
    }
}
