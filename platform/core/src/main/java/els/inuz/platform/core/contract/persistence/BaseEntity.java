package els.inuz.platform.core.contract.persistence;

import jakarta.persistence.*;

import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence identity and optimistic locking; mutations remain the owning domain's responsibility.
 */
@MappedSuperclass
public abstract class BaseEntity {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "lock_counter", nullable = false)
    private long lockCounter;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public UUID getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getLockCounter() {
        return lockCounter;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    protected void delete() {
        if (deletedAt == null) deletedAt = Instant.now();
    }

    @PrePersist
    protected void created() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    protected void updated() {
        updatedAt = Instant.now();
    }
}
