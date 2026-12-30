package els.inuz.feature.sample.domain;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;

import org.junit.jupiter.api.Test;

import java.util.UUID;

/** Exercises sample-domain text/version rules without starting Spring or a database. */
class SampleEntryTest {
    /**
     * Checks accepted content, invalid text and stale expected versions at the domain boundary
     * before persistence.
     */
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
