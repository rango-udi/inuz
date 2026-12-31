package els.inuz.platform.settings.contract.definition;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;

import org.junit.jupiter.api.Test;

/**
 * Exercises wire/storage boundaries and invalid code-owned registrations without a Spring context.
 */
class SettingDefinitionTest {
    /** Only exact canonical booleans and signed 64-bit decimal integers are accepted. */
    @Test
    void canonicalNumbersAndBooleans() {
        assertEquals("false", SettingType.BOOLEAN.validate("false"));
        assertEquals("true", SettingType.BOOLEAN.validate("true"));
        for (String invalid : new String[] {"TRUE", "1", " true", "false\n", ""})
            assertThrows(BusinessException.class, () -> SettingType.BOOLEAN.validate(invalid));
        for (String valid :
                new String[] {
                    "0", "-1", Long.toString(Long.MIN_VALUE), Long.toString(Long.MAX_VALUE)
                }) assertEquals(valid, SettingType.INTEGER.validate(valid));
        for (String invalid :
                new String[] {"+1", "01", "-0", "1.0", "9223372036854775808", " 1", ""})
            assertThrows(BusinessException.class, () -> SettingType.INTEGER.validate(invalid));
    }

    /** Limits count UTF-8 bytes rather than Java chars, and malformed Unicode/NUL fail closed. */
    @Test
    void unicodeAndByteBoundaries() {
        assertEquals("", SettingType.STRING.validate(""));
        assertEquals("é".repeat(2048), SettingType.STRING.validate("é".repeat(2048)));
        assertEquals("😀".repeat(1024), SettingType.STRING.validate("😀".repeat(1024)));
        for (String invalid :
                new String[] {"é".repeat(2049), "😀".repeat(1025), "\uD800", "\uDC00", "a\0b"})
            assertThrows(BusinessException.class, () -> SettingType.STRING.validate(invalid));
        assertThrows(BusinessException.class, () -> SettingType.STRING.validate(null));
    }

    /** Bad module registrations fail at startup; the API cannot add arbitrary keys or types. */
    @Test
    void validatesDefinitionsAndDefaults() {
        assertEquals(
                "true",
                new SettingDefinition("sample.entries.create-enabled", SettingType.BOOLEAN, "true")
                        .defaultValue());
        for (String invalid :
                new String[] {
                    "one", "Upper.key", "sample..key", "sample.key_", "x." + "a".repeat(127)
                })
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new SettingDefinition(invalid, SettingType.STRING, ""));
        assertThrows(
                IllegalArgumentException.class,
                () -> new SettingDefinition("sample.flag", SettingType.BOOLEAN, "1"));
        assertThrows(
                IllegalArgumentException.class,
                () -> new SettingDefinition("sample.flag", null, "true"));
    }
}
