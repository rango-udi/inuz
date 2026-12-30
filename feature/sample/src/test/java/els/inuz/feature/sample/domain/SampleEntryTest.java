package els.inuz.feature.sample.domain;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;

import org.junit.jupiter.api.Test;

import java.util.UUID;

class SampleEntryTest {
    @Test
    void textBoundsAndExpectedVersionAreDomainRules() {
        assertThrows(
                BusinessException.class, () -> new SampleEntry(UUID.randomUUID(), " ", "", null));
        assertThrows(
                BusinessException.class,
                () -> new SampleEntry(UUID.randomUUID(), "title", "b".repeat(2001), null));
        var entry = new SampleEntry(UUID.randomUUID(), " title ", "body", null);
        assertEquals("title", entry.getTitle());
        assertThrows(BusinessException.class, () -> entry.update("changed", "", 1));
        entry.update("changed", "", 0);
        assertEquals("changed", entry.getTitle());
        entry.remove(0);
        assertNotNull(entry.getDeletedAt());
    }
}
