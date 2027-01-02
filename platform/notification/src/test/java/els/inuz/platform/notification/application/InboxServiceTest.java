package els.inuz.platform.notification.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.identity.CurrentUser;
import els.inuz.platform.notification.application.port.outbound.NotificationRepository;
import els.inuz.platform.notification.contract.delivery.Delivery;
import els.inuz.platform.notification.contract.error.NotificationError;
import els.inuz.platform.tenancy.contract.context.TenantContext;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Supplier;

/** Policy tests; disposable PostgreSQL separately proves RLS, receipt concurrency and rollback. */
class InboxServiceTest {
    /** Server-established actor changed by tests to check recipient and tenant boundaries. */
    private CurrentUser actor;

    /** Mock port verifies scope arguments without pretending to implement database RLS. */
    private NotificationRepository repository;

    /** Metadata-only audit writer whose call count is checked on idempotent operations. */
    private AuditTrail audit;

    /** Real use-case implementation with synchronous scoped test boundaries. */
    private InboxService service;

    /** Synthetic UUIDv7 notification position, independent of wall-clock timing. */
    private static final UUID ID = UUID.fromString("01940000-0000-7000-8000-000000000001");

    /** Fixed creation timestamp used by receipt assertions. */
    private static final OffsetDateTime CREATED = OffsetDateTime.parse("2027-01-01T00:00:00Z");

    /** Builds trusted actor and scoped mock transactions for each isolated policy test. */
    @BeforeEach
    void prepare() {
        actor = new CurrentUser(UUID.randomUUID(), "tenant-a", Set.of("notification:read"));
        repository = mock(NotificationRepository.class);
        audit = mock(AuditTrail.class);
        var tx = mock(TenantTransactions.class);
        doAnswer(i -> scoped(i.getArgument(0), i.getArgument(1))).when(tx).read(anyString(), any());
        doAnswer(i -> scoped(i.getArgument(0), i.getArgument(1)))
                .when(tx)
                .write(anyString(), any());
        service = new InboxService(repository, () -> actor, tx, audit, 20);
    }

    /** Executes only a synchronous test scope; it is not a database transaction simulation. */
    private Object scoped(String tenant, Supplier<?> work) {
        try (var ignored = TenantContext.open(tenant)) {
            return work.get();
        }
    }

    /** Produces a synthetic immutable event with the current actor as recipient. */
    private Delivery delivery() {
        return new Delivery(
                UUID.randomUUID(),
                actor.id(),
                actor.id(),
                UUID.randomUUID(),
                "Title",
                "Body",
                "en");
    }

    /** Requires permission before any read, receipt mutation or count lookup. */
    @Test
    void permissionChecksPrecedeRepositoryAccess() {
        actor = new CurrentUser(actor.id(), actor.tenantId(), Set.of());
        assertThrows(BusinessException.class, () -> service.find(ID));
        assertThrows(BusinessException.class, () -> service.markRead(ID));
        assertThrows(BusinessException.class, () -> service.list(1, null, false));
        assertThrows(BusinessException.class, () -> service.unreadCount());
        verifyNoInteractions(repository, audit);
    }

    /** Cursors are bound to the actor, tenant, filter and canonical UUIDv7 position. */
    @Test
    void paginationBindsSelectionScopeAndUsesLookAhead() {
        var row = new NotificationRepository.Stored(ID, delivery(), CREATED, null);
        when(repository.list(actor.id(), null, false, 2))
                .thenReturn(
                        List.of(
                                row,
                                new NotificationRepository.Stored(
                                        UUID.fromString("01940000-0000-7000-8000-000000000000"),
                                        row.delivery(),
                                        CREATED,
                                        null)));
        var page = service.list(1, null, false);
        assertTrue(page.pageInfo().hasNextPage());
        assertEquals(1, page.edges().size());
        String cursor = page.pageInfo().endCursor();
        when(repository.list(actor.id(), ID, false, 2)).thenReturn(List.of());
        assertTrue(service.list(1, cursor, false).edges().isEmpty());
        assertEquals(
                NotificationError.INVALID_CURSOR,
                assertThrows(BusinessException.class, () -> service.list(1, cursor, true)).error());
        actor = new CurrentUser(UUID.randomUUID(), actor.tenantId(), actor.permissions());
        assertThrows(BusinessException.class, () -> service.list(1, cursor, false));
        actor = new CurrentUser(row.delivery().recipientId(), "tenant-b", actor.permissions());
        assertThrows(BusinessException.class, () -> service.list(1, cursor, false));
        assertThrows(BusinessException.class, () -> service.list(21, null, false));
        assertThrows(BusinessException.class, () -> service.list(-1, null, false));
        assertThrows(BusinessException.class, () -> service.list(1, "bad", false));
        assertNull(TenantContext.current());
    }

    /** First acknowledgement audits once; repeated acknowledgements preserve the timestamp. */
    @Test
    void acknowledgementIsIdempotentAndPrivate() {
        var row =
                new NotificationRepository.Stored(ID, delivery(), CREATED, CREATED.plusSeconds(1));
        when(repository.markRead(ID, actor.id()))
                .thenReturn(
                        new NotificationRepository.Change(row, true),
                        new NotificationRepository.Change(row, false));
        assertEquals(service.markRead(ID), service.markRead(ID));
        verify(audit, times(1))
                .append(
                        any(),
                        eq(actor.tenantId()),
                        eq(actor.id()),
                        eq("notification.read"),
                        eq(ID));
        UUID other = UUID.randomUUID();
        when(repository.markRead(other, actor.id()))
                .thenReturn(new NotificationRepository.Change(null, false));
        assertEquals(
                NotificationError.NOT_AVAILABLE,
                assertThrows(BusinessException.class, () -> service.markRead(other)).error());
        assertNull(service.find(other));
    }

    /** New trusted delivery creates an audit record in the active tenant boundary. */
    @Test
    void firstDeliveryAuditsItsStableResourceIdentity() {
        var source = delivery();
        when(repository.recipientExists(actor.id())).thenReturn(true);
        when(repository.deliver(source))
                .thenReturn(
                        new NotificationRepository.Change(
                                new NotificationRepository.Stored(ID, source, CREATED, null),
                                true));
        try (var ignored = TenantContext.open("tenant-a")) {
            assertEquals(ID, service.deliver(source));
        }
        verify(audit)
                .append(
                        any(),
                        eq("tenant-a"),
                        eq(source.actorId()),
                        eq("notification.delivered"),
                        eq(ID));
    }

    /** Replay preserves the first text and read receipt even after template wording changes. */
    @Test
    void trustedReplayPreservesFirstDelivery() {
        var original = delivery();
        when(repository.recipientExists(actor.id())).thenReturn(true);
        when(repository.deliver(any()))
                .thenReturn(
                        new NotificationRepository.Change(
                                new NotificationRepository.Stored(
                                        ID, original, CREATED, CREATED.plusSeconds(1)),
                                false));
        var changedText =
                new Delivery(
                        original.eventId(),
                        original.actorId(),
                        original.recipientId(),
                        original.resourceId(),
                        "New title",
                        "New body",
                        "en");
        assertThrows(BusinessException.class, () -> service.deliver(original));
        try (var ignored = TenantContext.open("tenant-a")) {
            assertEquals(ID, service.deliver(changedText));
        }
        verifyNoInteractions(audit);
    }

    /** Source identity conflicts and recipients outside the tenant are refused before audit. */
    @Test
    void rejectsConflictingSourceAndMissingRecipient() {
        var original = delivery();
        when(repository.recipientExists(actor.id())).thenReturn(true);
        when(repository.deliver(any()))
                .thenReturn(
                        new NotificationRepository.Change(
                                new NotificationRepository.Stored(ID, original, CREATED, null),
                                false));
        try (var ignored = TenantContext.open("tenant-a")) {
            var conflict =
                    new Delivery(
                            original.eventId(),
                            original.actorId(),
                            original.recipientId(),
                            UUID.randomUUID(),
                            "Title",
                            "Body",
                            "en");
            assertEquals(
                    NotificationError.CONFLICTING_DELIVERY,
                    assertThrows(BusinessException.class, () -> service.deliver(conflict)).error());
            when(repository.recipientExists(actor.id())).thenReturn(false);
            assertEquals(
                    NotificationError.RECIPIENT_UNAVAILABLE,
                    assertThrows(BusinessException.class, () -> service.deliver(original)).error());
        }
        verifyNoInteractions(audit);
    }

    /** Infrastructure audit failures are propagated rather than returned as successful receipts. */
    @Test
    void auditFailureEscapesWriteBoundary() {
        var row =
                new NotificationRepository.Stored(ID, delivery(), CREATED, CREATED.plusSeconds(1));
        when(repository.markRead(ID, actor.id()))
                .thenReturn(new NotificationRepository.Change(row, true));
        doThrow(new IllegalStateException("synthetic audit failure"))
                .when(audit)
                .append(any(), anyString(), any(), anyString(), any());
        assertThrows(IllegalStateException.class, () -> service.markRead(ID));
        assertNull(TenantContext.current());
    }
}
