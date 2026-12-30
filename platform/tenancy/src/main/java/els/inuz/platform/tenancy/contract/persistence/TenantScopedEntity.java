package els.inuz.platform.tenancy.contract.persistence;

import els.inuz.platform.core.contract.persistence.BaseEntity;

import jakarta.persistence.*;

import org.hibernate.annotations.TenantId;

/**
 * JPA base that binds a row to the Hibernate tenant selected before session creation.
 *
 * <p>Extend it for tenant-owned entities and retain an explicit PostgreSQL RLS policy; the
 * annotation is an ORM filter, not a replacement for database protection.
 */
@MappedSuperclass
public abstract class TenantScopedEntity extends BaseEntity {
    /**
     * The tenant assigned by Hibernate's resolver on insertion; not editable through this entity.
     */
    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private String tenantId;

    /**
     * Exposes the mapped organization identifier.
     *
     * @return the mapped tenant; it may be null before Hibernate assigns it
     */
    public String getTenantId() {
        return tenantId;
    }
}
