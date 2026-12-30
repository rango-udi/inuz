package els.inuz.feature.sample.application;

import els.inuz.feature.sample.application.port.outbound.SampleRepository;
import els.inuz.feature.sample.contract.SampleEntryCreated;
import els.inuz.feature.sample.domain.SampleEntry;
import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.iam.contract.identity.CurrentUser;
import els.inuz.platform.iam.contract.identity.CurrentUserProvider;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class SampleService {
    private final SampleRepository repository;
    private final AuditTrail audit;
    private final CurrentUserProvider current;
    private final TenantTransactions transactions;
    private final ApplicationEventPublisher events;
    private final int maximum;

    public record Entry(
            UUID id,
            String title,
            String body,
            long version,
            java.time.OffsetDateTime createdAt,
            UUID parentId) {}

    public record Edge(String cursor, Entry node) {}

    public record PageInfo(boolean hasNextPage, String endCursor) {}

    public record Connection(List<Edge> edges, PageInfo pageInfo) {}

    public SampleService(
            SampleRepository repository,
            AuditTrail audit,
            CurrentUserProvider current,
            TenantTransactions transactions,
            ApplicationEventPublisher events,
            @Value("${inuz.graphql.max-page-size}") int maximum) {
        this.repository = repository;
        this.audit = audit;
        this.current = current;
        this.transactions = transactions;
        this.events = events;
        this.maximum = maximum;
    }

    private Entry view(SampleEntry entry) {
        return new Entry(
                entry.getId(),
                entry.getTitle(),
                entry.getBody(),
                entry.getLockCounter(),
                entry.getCreatedAt().atOffset(java.time.ZoneOffset.UTC),
                entry.getParentId());
    }

    private SampleEntry owned(UUID id, CurrentUser user) {
        return repository.owned(id, user.id());
    }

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

    public Entry create(String title, String body, UUID parent) {
        var user = current.required();
        user.require("sample:write");
        return transactions.write(
                user.tenantId(),
                () -> {
                    if (parent != null && owned(parent, user) == null)
                        throw new BusinessException(CoreError.NOT_AVAILABLE);
                    var entry = new SampleEntry(user.id(), title, body, parent);
                    repository.add(entry);
                    repository.flush();
                    events.publishEvent(
                            new SampleEntryCreated(
                                    UUID.randomUUID(), user.tenantId(), user.id(), entry.getId()));
                    return view(entry);
                });
    }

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

    private String encode(UUID id, CurrentUser user) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        ("v1:" + user.tenantId() + ":" + user.id() + ":" + id)
                                .getBytes(StandardCharsets.UTF_8));
    }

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
