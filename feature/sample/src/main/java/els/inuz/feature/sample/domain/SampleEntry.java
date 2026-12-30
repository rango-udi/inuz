package els.inuz.feature.sample.domain;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.tenancy.contract.persistence.TenantScopedEntity;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "sample_entry")
public class SampleEntry extends TenantScopedEntity {
    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 2000)
    private String body;

    @Column(name = "parent_id", updatable = false)
    private UUID parentId;

    protected SampleEntry() {}

    public SampleEntry(UUID owner, String title, String body, UUID parent) {
        this.ownerId = owner;
        this.parentId = parent;
        change(title, body);
    }

    private void change(String title, String body) {
        if (title == null
                || title.isBlank()
                || title.length() > 200
                || body == null
                || body.length() > 2000) throw new BusinessException(CoreError.INVALID_DATA);
        this.title = title.strip();
        this.body = body;
    }

    public void update(String title, String body, long expectedVersion) {
        checkVersion(expectedVersion);
        change(title, body);
    }

    public void remove(long expectedVersion) {
        checkVersion(expectedVersion);
        delete();
    }

    private void checkVersion(long expected) {
        if (expected != getLockCounter()) throw new BusinessException(CoreError.CONCURRENT_UPDATE);
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public UUID getParentId() {
        return parentId;
    }
}
