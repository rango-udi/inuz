package els.inuz.platform.iam.adapter.http;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RequestLimitsTest {
    @Test
    void identitiesAreLimitedIndependentlyAndCapacityCannotResetLiveKeys() {
        var limit = new RequestLimits(2, 60, 3, 60);
        assertTrue(limit.allow("a", true));
        assertTrue(limit.allow("a", true));
        assertFalse(limit.allow("a", true));
        assertTrue(limit.allow("b", true));
        for (int i = 2; i < 10000; i++) assertTrue(limit.allow("key-" + i, true));
        assertFalse(limit.allow("overflow", true));
        assertFalse(limit.allow("a", true));
    }
}
