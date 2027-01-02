package els.inuz.feature.sample.application;

import els.inuz.feature.sample.application.port.outbound.SampleRepository;
import els.inuz.feature.sample.contract.SampleEntryCreated;
import els.inuz.feature.sample.domain.SampleEntry;
import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.iam.contract.identity.CurrentUser;
import els.inuz.platform.iam.contract.identity.CurrentUserProvider;
import els.inuz.platform.settings.contract.value.TenantSettings;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Application boundary for authenticated sample CRUD, owner-scoped pagination and creation events.
 *
 * <p>Spring injects the current-user provider and tenant transaction boundary. HTTP GraphQL
 * adapters call this service rather than passing a tenant or owner from input. For an injected
 * service, {@code list(1, null)} returns at most one edge and a cursor for the same current
 * user/tenant; pass that returned cursor to the next call. A cursor is an opaque position, not
 * authorization evidence.
 */
@Service
public class SampleService {
    /**
     * Tenant-local BOOLEAN policy controlling creation only; reads, updates and deletion remain
     * available.
     */
    public static final String CREATE_ENABLED = "sample.entries.create-enabled";

    /** Fresh tenant configuration evaluated inside the resource creation transaction. */
    private final TenantSettings settings;

    /** The sample module's persistence port, always used inside the tenant boundary. */
    private final SampleRepository repository;

    /** Audit metadata writer used in update/delete transactions. */
    private final AuditTrail audit;

    /** The security-adapter provider of the authenticated tenant and owner. */
    private final CurrentUserProvider current;

    /** The boundary that selects Hibernate and PostgreSQL tenant scope before data access. */
    private final TenantTransactions transactions;

    /**
     * The application event publisher whose durable registry participates in the write transaction.
     */
    private final ApplicationEventPublisher events;

    /** The positive configured maximum page size; first + 1 remains within the integer range. */
    private final int maximum;

    /**
     * Immutable GraphQL-facing view without a JPA entity or another owner's data.
     *
     * @param id the persisted UUIDv7 entry identity
     * @param title the validated display title
     * @param body the entry content visible to the authorized caller
     * @param version the current optimistic-lock value to supply on later changes
     * @param createdAt the creation instant rendered with UTC offset
     * @param parentId the parent identity, or null
     */
    public record Entry(
            UUID id,
            String title,
            String body,
            long version,
            java.time.OffsetDateTime createdAt,
            UUID parentId) {}

    /**
     * One keyset page edge; clients pass the cursor back unchanged.
     *
     * @param cursor the opaque canonical position scoped to tenant and account
     * @param node the authorized entry view at that position
     */
    public record Edge(String cursor, Entry node) {}

    /**
     * Forward-pagination metadata computed from the look-ahead row.
     *
     * @param hasNextPage whether another row exists after the returned edges
     * @param endCursor the final edge's cursor, or null for an empty edge list
     */
    public record PageInfo(boolean hasNextPage, String endCursor) {}

    /**
     * An owner-scoped page; it is not a snapshot guarantee across later page requests.
     *
     * @param edges the ordered returned entries and their opaque positions
     * @param pageInfo the look-ahead result and next-request position
     */
    public record Connection(List<Edge> edges, PageInfo pageInfo) {}

    /**
     * Wires the authenticated use cases without opening a transaction.
     *
     * @param repository the sample persistence port
     * @param audit the transaction-bound audit writer
     * @param current the server-established user provider
     * @param transactions the tenant-aware transaction boundary
     * @param events the durable in-transaction event publisher
     * @param maximum the validated maximum page size
     * @param settings effective tenant application configuration; not installation settings
     */
    public SampleService(
            SampleRepository repository,
            AuditTrail audit,
            CurrentUserProvider current,
            TenantTransactions transactions,
            ApplicationEventPublisher events,
            @Value("${inuz.graphql.max-page-size}") int maximum,
            TenantSettings settings) {
        this.repository = repository;
        this.audit = audit;
        this.current = current;
        this.transactions = transactions;
        this.events = events;
        this.maximum = maximum;
        this.settings = settings;
    }

    /**
     * Copies only API-facing entry fields and renders the creation instant at UTC; the entity
     * itself never crosses the API boundary.
     */
    private Entry view(SampleEntry entry) {
        return new Entry(
                entry.getId(),
                entry.getTitle(),
                entry.getBody(),
                entry.getLockCounter(),
                entry.getCreatedAt().atOffset(java.time.ZoneOffset.UTC),
                entry.getParentId());
    }

    /**
     * Queries the selected tenant's active entry with the current actor's account ID as the owner
     * predicate.
     */
    private SampleEntry owned(UUID id, CurrentUser user) {
        return repository.owned(id, user.id());
    }

    /**
     * Requires sample:read and returns an active entry only in the current tenant and owner scope.
     *
     * @param id the requested resource identity
     * @return the entry view, or null without revealing another owner's resource
     */
    public Entry find(UUID id) {
        var user = current.required();
        user.require("sample:read");
        return transactions.read(
                user.tenantId(),
                () -> {
                    var row = owned(id, user);
                    return row == null ? null : view(row);
                });
    }

    /**
     * Requires sample:read, validates a same-user/tenant cursor and fetches one look-ahead row to
     * compute hasNextPage.
     *
     * @param first the requested edge count, from zero to the configured maximum
     * @param after the exact returned cursor, or null for the first page
     * @return an ordered edge list and end-cursor metadata
     * @throws BusinessException if page bounds, cursor format, scope or permissions are invalid
     */
    public Connection list(int first, String after) {
        if (first < 0 || first > maximum) throw new BusinessException(CoreError.INVALID_DATA);
        var user = current.required();
        user.require("sample:read");
        UUID start = after == null ? null : decode(after, user);
        return transactions.read(
                user.tenantId(),
                () -> {
                    var rows = repository.list(user.id(), start, first + 1);
                    boolean more = rows.size() > first;
                    List<Edge> edges =
                            rows.stream()
                                    .limit(first)
                                    .map(e -> new Edge(encode(e.getId(), user), view(e)))
                                    .toList();
                    return new Connection(
                            edges,
                            new PageInfo(more, edges.isEmpty() ? null : edges.getLast().cursor()));
                });
    }

    /**
     * Requires sample:write, validates an optional active same-owner parent, flushes the row and
     * publishes creation metadata in the same transaction.
     *
     * @param title the required title within domain bounds
     * @param body the required body, including an empty string
     * @param parent an active same-owner parent, or null
     * @return the persisted entry view
     * @throws BusinessException if permission, parent scope or content checks fail
     */
    public Entry create(String title, String body, UUID parent) {
        return create(title, body, parent, Locale.ENGLISH);
    }

    /**
     * Creates with a captured delivery language for asynchronous event processing.
     *
     * @param title required validated title
     * @param body literal entry content
     * @param parent optional active same-owner parent
     * @param locale source-request locale; unsupported/missing languages use English
     * @return the committed entry view, subject to an enclosing transaction
     */
    public Entry create(String title, String body, UUID parent, Locale locale) {
        var user = current.required();
        user.require("sample:write");
        return transactions.write(
                user.tenantId(),
                () -> {
                    settings.requireEnabled(CREATE_ENABLED);
                    if (parent != null && owned(parent, user) == null)
                        throw new BusinessException(CoreError.NOT_AVAILABLE);
                    var entry = new SampleEntry(user.id(), title, body, parent);
                    repository.add(entry);
                    repository.flush();
                    events.publishEvent(
                            new SampleEntryCreated(
                                    UUID.randomUUID(),
                                    user.tenantId(),
                                    user.id(),
                                    entry.getId(),
                                    locale == null ? "en" : locale.toLanguageTag()));
                    return view(entry);
                });
    }

    /**
     * Requires sample:write and current ownership, updates at the expected version, then appends
     * audit metadata in the same transaction.
     *
     * @param id the current user's entry
     * @param title the replacement title
     * @param body the replacement body
     * @param version the last version read by the client
     * @return the flushed entry view with its mapped version
     * @throws BusinessException if permission, ownership, content or the expected version is
     *     invalid
     */
    public Entry update(UUID id, String title, String body, long version) {
        var user = current.required();
        user.require("sample:write");
        return transactions.write(
                user.tenantId(),
                () -> {
                    var entry = owned(id, user);
                    if (entry == null) throw new BusinessException(CoreError.NOT_AVAILABLE);
                    entry.update(title, body, version);
                    repository.flush();
                    audit.append(
                            UUID.randomUUID(),
                            user.tenantId(),
                            user.id(),
                            "sample.entry.updated",
                            entry.getId());
                    return view(entry);
                });
    }

    /**
     * Requires sample:write and ownership, soft-deletes at the expected version and records the
     * audit change atomically.
     *
     * @param id the current user's active entry
     * @param version the last version read by the client
     * @return the resulting view; subsequent normal reads exclude the row
     */
    public Entry remove(UUID id, long version) {
        var user = current.required();
        user.require("sample:write");
        return transactions.write(
                user.tenantId(),
                () -> {
                    var entry = owned(id, user);
                    if (entry == null) throw new BusinessException(CoreError.NOT_AVAILABLE);
                    entry.remove(version);
                    repository.flush();
                    audit.append(
                            UUID.randomUUID(),
                            user.tenantId(),
                            user.id(),
                            "sample.entry.deleted",
                            entry.getId());
                    return view(entry);
                });
    }

    /**
     * Encodes format version, tenant, account and UUID as canonical unpadded base64url; callers
     * must not treat encoding as a signature.
     */
    private String encode(UUID id, CurrentUser user) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        ("v1:" + user.tenantId() + ":" + user.id() + ":" + id)
                                .getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Rejects oversized, malformed, noncanonical or differently scoped cursor values before opening
     * the read transaction.
     */
    private UUID decode(String cursor, CurrentUser user) {
        try {
            if (cursor.length() > 512) throw new IllegalArgumentException();
            String text = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String prefix = "v1:" + user.tenantId() + ":" + user.id() + ":";
            if (!text.startsWith(prefix)) throw new IllegalArgumentException();
            UUID id = UUID.fromString(text.substring(prefix.length()));
            if (!encode(id, user).equals(cursor)) throw new IllegalArgumentException();
            return id;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(CoreError.INVALID_DATA);
        }
    }
}
