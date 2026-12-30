package els.inuz.feature.sample.domain;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.tenancy.contract.persistence.TenantScopedEntity;

import jakarta.persistence.*;

import java.util.UUID;

/**
 * Tenant-owned, owner-restricted sample content with optimistic updates and soft deletion.
 *
 * <p>The application service verifies ownership and any active parent before construction. Creating
 * this object does not assign its tenant/UUID or write a row; Hibernate supplies inherited metadata
 * inside TenantTransactions. For example, {@code new SampleEntry(ownerId, "First entry", "", null)}
 * creates an unpersisted root entry. Title and body limits use String.length, before title
 * stripping.
 */
@Entity
@Table(name = "sample_entry")
public class SampleEntry extends TenantScopedEntity {
    /**
     * The creating account; immutable after insertion and selected by the server, not the request.
     */
    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    /** Nonblank title of at most 200 UTF-16 code units before stripping outer whitespace. */
    @Column(nullable = false, length = 200)
    private String title;

    /** Non-null content of at most 2,000 UTF-16 code units; an empty string is permitted. */
    @Column(nullable = false, length = 2000)
    private String body;

    /**
     * Optional immutable parent identity; the service verifies active same-owner scope and the
     * database enforces same tenant.
     */
    @Column(name = "parent_id", updatable = false)
    private UUID parentId;

    /**
     * JPA-only construction path; application code must use the constructor that validates content.
     */
    protected SampleEntry() {}

    /**
     * Creates unpersisted content; parent ownership and account authorization are the service's
     * responsibility.
     *
     * @param owner the authenticated creator account
     * @param title the required nonblank title, at most 200 code units
     * @param body the required body, at most 2,000 code units
     * @param parent the already checked parent identity, or null
     * @throws BusinessException if title or body violates the content bounds
     */
    public SampleEntry(UUID owner, String title, String body, UUID parent) {
        this.ownerId = owner;
        this.parentId = parent;
        change(title, body);
    }

    /**
     * Validates raw text bounds, strips only the title and retains the body exactly as supplied.
     */
    private void change(String title, String body) {
        if (title == null
                || title.isBlank()
                || title.length() > 200
                || body == null
                || body.length() > 2000) throw new BusinessException(CoreError.INVALID_DATA);
        this.title = title.strip();
        this.body = body;
    }

    /**
     * Checks the client's version before replacing text; the repository must flush so Hibernate can
     * perform the atomic version check.
     *
     * @param title the replacement nonblank title
     * @param body the replacement non-null body
     * @param expectedVersion the version read by the client
     * @throws BusinessException if the version is stale or the text is invalid
     */
    public void update(String title, String body, long expectedVersion) {
        checkVersion(expectedVersion);
        change(title, body);
    }

    /**
     * Checks the expected version and marks soft deletion; it does not remove the SQL row.
     *
     * @param expectedVersion the version read by the client
     * @throws BusinessException if the expected version is stale
     */
    public void remove(long expectedVersion) {
        checkVersion(expectedVersion);
        delete();
    }

    /**
     * Rejects a client version that differs from the mapped optimistic-lock value; Hibernate still
     * guards concurrent commits.
     */
    private void checkVersion(long expected) {
        if (expected != getLockCounter()) throw new BusinessException(CoreError.CONCURRENT_UPDATE);
    }

    /**
     * Exposes the immutable creator used by ownership queries.
     *
     * @return the creator account ID
     */
    public UUID getOwnerId() {
        return ownerId;
    }

    /**
     * Exposes the validated display title.
     *
     * @return the stripped title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Exposes stored entry content.
     *
     * @return the unchanged non-null body
     */
    public String getBody() {
        return body;
    }

    /**
     * Exposes the immutable parent reference.
     *
     * @return the parent ID, or null for a root entry
     */
    public UUID getParentId() {
        return parentId;
    }
}
