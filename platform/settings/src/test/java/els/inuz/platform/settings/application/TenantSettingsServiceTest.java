package els.inuz.platform.settings.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.identity.CurrentUser;
import els.inuz.platform.settings.application.port.outbound.SettingRepository;
import els.inuz.platform.settings.contract.definition.*;
import els.inuz.platform.settings.contract.error.SettingsError;
import els.inuz.platform.tenancy.contract.context.TenantContext;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.function.Supplier;

/** Service policy tests; real PostgreSQL integration separately verifies CAS, RLS and rollback. */
class TenantSettingsServiceTest {
    /** Synthetic actor replaced by tests to exercise tenant and permission boundaries. */
    private CurrentUser actor;

    /** Fake tenant-local storage; not evidence for database RLS behavior. */
    private MemoryRepository repository;

    /** Captures audit calls without logging setting values. */
    private AuditTrail audit;

    /** Use cases with real registry and fake transaction/storage adapters. */
    private TenantSettingsService service;

    /**
     * Sets up two registered types and transaction callbacks that establish/clear tenant context.
     */
    @BeforeEach
    void prepare() {
        actor =
                new CurrentUser(
                        UUID.randomUUID(), "tenant-a", Set.of("settings:read", "settings:write"));
        repository = new MemoryRepository();
        audit = mock(AuditTrail.class);
        var tx = mock(TenantTransactions.class);
        doAnswer(invocation -> scoped(invocation.getArgument(0), invocation.getArgument(1)))
                .when(tx)
                .read(anyString(), any());
        doAnswer(invocation -> scoped(invocation.getArgument(0), invocation.getArgument(1)))
                .when(tx)
                .write(anyString(), any());
        var registry =
                new SettingRegistry(
                        List.of(
                                () ->
                                        List.of(
                                                new SettingDefinition(
                                                        "sample.flag", SettingType.BOOLEAN, "true"),
                                                new SettingDefinition(
                                                        "sample.text",
                                                        SettingType.STRING,
                                                        "default"))));
        service = new TenantSettingsService(registry, repository, () -> actor, tx, audit);
    }

    /**
     * Runs a synchronous stub boundary and restores the prior thread context even after failure.
     */
    private Object scoped(String tenant, Supplier<?> work) {
        try (var ignored = TenantContext.open(tenant)) {
            return work.get();
        }
    }

    /** A reset retains version history; old version-0 writes cannot win after a set/reset cycle. */
    @Test
    void resetRetainsVersionAndAuditIdentity() {
        assertEquals(0, service.setting("sample.flag").version());
        var set = service.set("sample.flag", "false", 0);
        assertEquals(1, set.version());
        assertTrue(set.overridden());
        var reset = service.reset("sample.flag", 1);
        assertEquals(2, reset.version());
        assertFalse(reset.overridden());
        assertEquals("true", reset.value());
        assertEquals(
                SettingsError.CONCURRENT_UPDATE,
                assertThrows(BusinessException.class, () -> service.set("sample.flag", "false", 0))
                        .error());
        verify(audit)
                .append(any(), eq("tenant-a"), eq(actor.id()), eq("settings.value.changed"), any());
        verify(audit)
                .append(any(), eq("tenant-a"), eq(actor.id()), eq("settings.value.reset"), any());
        assertNull(TenantContext.current());
    }

    /** Same key is independently defaulted or overridden in different trusted tenant scopes. */
    @Test
    void readsFreshTenantValuesAndRejectsDisabledFlag() {
        service.set("sample.flag", "false", 0);
        try (var ignored = TenantContext.open("tenant-a")) {
            assertFalse(service.enabled("sample.flag"));
            assertEquals(
                    SettingsError.FEATURE_DISABLED,
                    assertThrows(
                                    BusinessException.class,
                                    () -> service.requireEnabled("sample.flag"))
                            .error());
        }
        actor = new CurrentUser(actor.id(), "tenant-b", actor.permissions());
        assertEquals("true", service.setting("sample.flag").value());
        try (var ignored = TenantContext.open("tenant-b")) {
            assertTrue(service.enabled("sample.flag"));
        }
        assertThrows(BusinessException.class, () -> service.enabled("sample.flag"));
    }

    /**
     * Permission checks precede writes; malformed values/versions and unknown keys do not create
     * rows.
     */
    @Test
    void rejectsDeniedAndInvalidWrites() {
        assertThrows(BusinessException.class, () -> service.set("sample.flag", "TRUE", 0));
        assertThrows(BusinessException.class, () -> service.set("sample.flag", "true", -1));
        assertThrows(
                BusinessException.class, () -> service.set("sample.flag", "true", Long.MAX_VALUE));
        assertThrows(BusinessException.class, () -> service.set("unknown.flag", "true", 0));
        actor = new CurrentUser(actor.id(), actor.tenantId(), Set.of("settings:read"));
        assertThrows(BusinessException.class, () -> service.set("sample.flag", "false", 0));
        assertThrows(BusinessException.class, () -> service.reset("sample.flag", 0));
        assertEquals(0, service.setting("sample.flag").version());
        verifyNoInteractions(audit);
    }

    /**
     * Corrupt persisted type values are rejected rather than silently enabling a protected
     * operation.
     */
    @Test
    void storedValuesAreValidatedAndNonBooleanFlagsRejected() {
        repository.rows.put(
                "tenant-a:sample.flag",
                new SettingRepository.Stored(UUID.randomUUID(), "sample.flag", "corrupt", 1));
        assertThrows(BusinessException.class, () -> service.setting("sample.flag"));
        try (var ignored = TenantContext.open("tenant-a")) {
            assertThrows(BusinessException.class, () -> service.enabled("sample.flag"));
            assertThrows(BusinessException.class, () -> service.enabled("sample.text"));
        }
        assertEquals("true", service.reset("sample.flag", 1).value());
    }

    /**
     * Minimal scoped test adapter; CAS race and database atomicity are deliberately not simulated
     * here.
     */
    private static final class MemoryRepository implements SettingRepository {
        /** Rows keyed by trusted tenant and setting key. */
        private final Map<String, Stored> rows = new HashMap<>();

        /** {@inheritDoc} */
        public Stored find(String key) {
            return rows.get(TenantContext.required() + ":" + key);
        }

        /** {@inheritDoc} */
        public List<Stored> all() {
            String prefix = TenantContext.required() + ":";
            return rows.entrySet().stream()
                    .filter(e -> e.getKey().startsWith(prefix))
                    .map(Map.Entry::getValue)
                    .toList();
        }

        /** {@inheritDoc} */
        public Stored save(String key, String value, long expectedVersion) {
            var previous = find(key);
            if ((previous == null ? 0 : previous.version()) != expectedVersion) return null;
            var row =
                    new Stored(
                            previous == null ? UUID.randomUUID() : previous.id(),
                            key,
                            value,
                            expectedVersion + 1);
            rows.put(TenantContext.required() + ":" + key, row);
            return row;
        }
    }
}
