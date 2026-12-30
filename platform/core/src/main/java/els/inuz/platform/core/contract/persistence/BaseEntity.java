package els.inuz.platform.core.contract.persistence;

import jakarta.persistence.*;

import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA base for UUIDv7 identity, UTC instants, optimistic versions and soft deletion.
 *
 * <p>Extend this class for a mapped entity; use the tenancy base instead when data has a tenant.
 * Persist and flush through the owning repository before relying on the generated identity. The
 * owning domain decides when to change state; callbacks only maintain persistence metadata.
 */
@MappedSuperclass
public abstract class BaseEntity {
    /** Hibernate-assigned UUIDv7; null until persistence assigns an identity. */
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    /** Wall-clock creation instant set by the pre-persist callback; null beforehand. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Wall-clock instant set on insertion and on a Hibernate update callback. */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * Hibernate optimistic-lock value, initially zero; compare the client version before mutation.
     */
    @Version
    @Column(name = "lock_counter", nullable = false)
    private long lockCounter;

    /** Soft-deletion instant, or null while active; setting it does not issue SQL DELETE. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    /**
     * Exposes the persistence identity.
     *
     * @return the UUIDv7, or null before assignment
     */
    public UUID getId() {
        return id;
    }

    /**
     * Exposes the creation metadata.
     *
     * @return the creation instant, or null before pre-persist
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Exposes the most recent persistence callback time.
     *
     * @return the last insert/update instant, or null before pre-persist
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Exposes the version used in update and delete preconditions.
     *
     * @return the current mapped optimistic-lock value
     */
    public long getLockCounter() {
        return lockCounter;
    }

    /**
     * Allows repositories to exclude soft-deleted rows.
     *
     * @return the deletion instant, or null for an active row
     */
    public Instant getDeletedAt() {
        return deletedAt;
    }

    /**
     * Marks this object deleted once; the caller still has to flush and commit the owning
     * transaction.
     */
    protected void delete() {
        if (deletedAt == null) deletedAt = Instant.now();
    }

    /**
     * Initializes both timestamps before Hibernate inserts the row; no database clock is queried.
     */
    @PrePersist
    protected void created() {
        createdAt = updatedAt = Instant.now();
    }

    /**
     * Refreshes the wall-clock timestamp before a dirty row is updated; this is not a monotonic
     * clock.
     */
    @PreUpdate
    protected void updated() {
        updatedAt = Instant.now();
    }
}
