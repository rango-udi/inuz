package els.inuz.app.sample;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.feature.sample.contract.SampleEntryCreated;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

/** Protects the persisted event type name and additive delivery-language compatibility. */
class SampleEventCompatibilityTest {
    /** Legacy four-field JSON must remain readable and use the documented English fallback. */
    @Test
    void legacyEventPayloadRemainsReadable() {
        UUID event = UUID.randomUUID(), actor = UUID.randomUUID(), entry = UUID.randomUUID();
        String json =
                "{\"eventId\":\""
                        + event
                        + "\",\"tenantId\":\"tenant-a\",\"actorId\":\""
                        + actor
                        + "\",\"entryId\":\""
                        + entry
                        + "\"}";
        var decoded = JsonMapper.builder().build().readValue(json, SampleEntryCreated.class);
        assertEquals(new SampleEntryCreated(event, "tenant-a", actor, entry), decoded);
        assertEquals("en", decoded.languageTag());
        assertEquals(
                "els.inuz.feature.sample.contract.SampleEntryCreated",
                decoded.getClass().getName());
    }

    /** Language selection survives serialization without relying on a listener thread's locale. */
    @Test
    void selectedLanguageRoundTripsAndUnsupportedLanguageFallsBack() {
        UUID id = UUID.randomUUID();
        var mapper = JsonMapper.builder().build();
        var selected = new SampleEntryCreated(id, "tenant-a", id, id, "vi-VN");
        assertEquals("vi", selected.languageTag());
        assertEquals(
                selected,
                mapper.readValue(mapper.writeValueAsString(selected), SampleEntryCreated.class));
        assertEquals("en", new SampleEntryCreated(id, "tenant-a", id, id, "fr-FR").languageTag());
    }
}
