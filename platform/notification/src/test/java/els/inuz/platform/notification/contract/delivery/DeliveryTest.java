package els.inuz.platform.notification.contract.delivery;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.notification.contract.error.NotificationError;

import org.junit.jupiter.api.Test;

import java.util.UUID;

/** Checks literal content, Unicode and language bounds before persistence is attempted. */
class DeliveryTest {
    /** Constructs a synthetic delivery without opening a transaction. */
    private Delivery delivery(String title, String body, String language) {
        UUID id = UUID.randomUUID();
        return new Delivery(id, id, id, id, title, body, language);
    }

    /** Plain text is preserved, including angle brackets and permitted multiline body content. */
    @Test
    void preservesLiteralSupportedContent() {
        var d = delivery("<Example>", "First line\nSecond\tline", "vi");
        assertEquals("<Example>", d.title());
        assertEquals("First line\nSecond\tline", d.body());
    }

    /** UTF-8 bytes, rather than Java character count, determine the accepted size. */
    @Test
    void enforcesUtf8Bounds() {
        assertDoesNotThrow(() -> delivery("é".repeat(128), "a".repeat(4096), "en"));
        assertEquals(
                NotificationError.INVALID_INPUT,
                assertThrows(BusinessException.class, () -> delivery("é".repeat(129), "body", "en"))
                        .error());
        assertThrows(BusinessException.class, () -> delivery("title", "é".repeat(2049), "en"));
    }

    /** Invalid Unicode, blank content, title newlines and unsupported language tags are refused. */
    @Test
    void rejectsMalformedOrUnsupportedContent() {
        for (String title :
                new String[] {
                    null, " ", "line\nline", "line\u2028line", "line\u2029line", "bad\0", "\uD800"
                }) assertThrows(BusinessException.class, () -> delivery(title, "body", "en"));
        for (String body : new String[] {null, "", "\t", "bad\rline", "\uDC00"})
            assertThrows(BusinessException.class, () -> delivery("title", body, "en"));
        assertThrows(BusinessException.class, () -> delivery("title", "body", "vi-VN"));
        assertThrows(BusinessException.class, () -> delivery("title", "body", null));
        UUID id = UUID.randomUUID();
        assertThrows(
                BusinessException.class,
                () -> new Delivery(null, id, id, id, "title", "body", "en"));
    }
}
