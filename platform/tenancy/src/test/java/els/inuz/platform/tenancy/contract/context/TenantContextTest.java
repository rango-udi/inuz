package els.inuz.platform.tenancy.contract.context;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.platform.core.contract.error.BusinessException;

import org.junit.jupiter.api.Test;

/** Checks thread-local tenant scope cleanup and cross-tenant nesting rejection. */
class TenantContextTest {
    /**
     * Opens nested same-tenant scopes, rejects a different nested tenant and verifies
     * restoration/removal after closing.
     */
    @Test
    void scopesNeverLeakOrChangeTenant() {
        assertNull(TenantContext.current());
        try (var first = TenantContext.open("tenant-a")) {
            try (var nested = TenantContext.open("tenant-a")) {
                assertEquals("tenant-a", TenantContext.required());
            }
            assertThrows(BusinessException.class, () -> TenantContext.open("tenant-b"));
            assertEquals("tenant-a", TenantContext.required());
        }
        assertNull(TenantContext.current());
        assertThrows(BusinessException.class, TenantContext::required);
    }

    /**
     * Rejects malformed tenant IDs and proves a different thread does not inherit the selected
     * scope.
     */
    @Test
    void invalidIdentifiersAndOtherThreadsCannotInheritScope() throws Exception {
        assertThrows(BusinessException.class, () -> TenantContext.open(""));
        assertThrows(BusinessException.class, () -> TenantContext.open("a:b"));
        try (var scope = TenantContext.open("a")) {
            try (var worker = java.util.concurrent.Executors.newSingleThreadExecutor()) {
                assertNull(worker.submit(TenantContext::current).get());
            }
        }
    }
}
